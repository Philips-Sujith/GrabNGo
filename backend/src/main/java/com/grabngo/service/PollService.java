package com.grabngo.service;

import com.grabngo.dto.MenuDtos.CreateMenuItemRequest;
import com.grabngo.dto.MenuDtos.MenuItemResponse;
import com.grabngo.dto.PollDtos.*;
import com.grabngo.entity.*;
import com.grabngo.entity.enums.PollStatus;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PollService {

    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    private final VoteRepository voteRepository;
    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final MenuService menuService;
    private final Clock canteenClock;

    public PollService(PollRepository pollRepository,
                       PollOptionRepository pollOptionRepository,
                       VoteRepository voteRepository,
                       AdminRepository adminRepository,
                       StudentRepository studentRepository,
                       MenuService menuService,
                       Clock canteenClock) {
        this.pollRepository = pollRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.voteRepository = voteRepository;
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
        this.menuService = menuService;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public PollResponse createPoll(CreatePollRequest request, String adminUniqueId) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Poll end time must be after start time");
        }
        Admin admin = adminRepository.findByAdminUniqueIdAndActiveTrue(adminUniqueId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin account not found"));

        Poll poll = new Poll();
        poll.setTitle(request.title().trim());
        poll.setDescription(request.description() != null ? request.description().trim() : null);
        poll.setStartTime(request.startTime());
        poll.setEndTime(request.endTime());
        poll.setStatus(request.publishImmediately() ? PollStatus.ACTIVE : PollStatus.DRAFT);
        poll.setCreatedByAdmin(admin);

        for (PollOptionInput optInput : request.options()) {
            PollOption option = new PollOption();
            option.setDishName(optInput.dishName().trim());
            option.setDescription(optInput.description() != null ? optInput.description().trim() : null);
            option.setImageUrl(optInput.imageUrl() != null && !optInput.imageUrl().isBlank()
                    ? optInput.imageUrl().trim() : null);
            option.setVoteCount(0);
            poll.addOption(option);
        }

        return toResponse(pollRepository.save(poll));
    }

    @Transactional(readOnly = true)
    public List<PollResponse> getAllPolls() {
        return pollRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PollResponse> getActivePollsForStudents() {
        return pollRepository.findByStatusOrderByCreatedAtDesc(PollStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PollResponse getPollResults(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));
        return toResponse(poll);
    }

    @Transactional
    public PollResponse publishPoll(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));
        if (poll.getStatus() == PollStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Closed polls cannot be published");
        }
        poll.setStatus(PollStatus.ACTIVE);
        return toResponse(pollRepository.save(poll));
    }

    @Transactional
    public PollResponse closePoll(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));
        if (poll.getStatus() == PollStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Poll is already closed");
        }
        poll.setStatus(PollStatus.CLOSED);
        poll.setClosedAt(LocalDateTime.now(canteenClock));
        return toResponse(pollRepository.save(poll));
    }

    /**
     * Separate explicit admin action to select the winning dish.
     * Does NOT automatically add the dish to the live menu.
     */
    @Transactional
    public PollResponse selectWinner(Long pollId, Long winningOptionId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));
        boolean belongsToPoll = poll.getOptions().stream()
                .anyMatch(o -> o.getId().equals(winningOptionId));
        if (!belongsToPoll) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected option does not belong to this poll");
        }
        if (poll.getStatus() == PollStatus.ACTIVE) {
            poll.setStatus(PollStatus.CLOSED);
            poll.setClosedAt(LocalDateTime.now(canteenClock));
        }
        poll.setWinningOptionId(winningOptionId);
        return toResponse(pollRepository.save(poll));
    }

    /**
     * Explicit admin follow-up action after selecting a winner to introduce it into today's live menu.
     */
    @Transactional
    public MenuItemResponse introduceWinnerToMenu(Long pollId, IntroduceWinnerToMenuRequest request) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));

        PollOption option = poll.getOptions().stream()
                .filter(o -> o.getId().equals(request.winningOptionId()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Winning option not found in poll"));

        if (poll.getWinningOptionId() == null) {
            poll.setWinningOptionId(option.getId());
        }

        MenuItemResponse createdMenuItem = menuService.addDishToDailyMenu(new CreateMenuItemRequest(
                option.getDishName(),
                request.description() != null && !request.description().isBlank()
                        ? request.description() : option.getDescription(),
                request.price(),
                request.category(),
                request.initialQuantity(),
                request.imageUrl() != null && !request.imageUrl().isBlank()
                        ? request.imageUrl() : option.getImageUrl()
        ));

        poll.setIntroducedDishId(createdMenuItem.dishId());
        pollRepository.save(poll);
        return createdMenuItem;
    }

    @Transactional
    public PollResponse castStudentVote(Long pollId, Long optionId, String registrationNumber) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll not found"));

        LocalDateTime now = LocalDateTime.now(canteenClock);
        if (poll.getStatus() != PollStatus.ACTIVE || now.isBefore(poll.getStartTime()) || now.isAfter(poll.getEndTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Voting is not currently open for this poll");
        }

        Student student = studentRepository.findByRegistrationNumberAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        if (voteRepository.existsByPollIdAndStudentId(pollId, student.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already voted in this poll");
        }

        PollOption option = pollOptionRepository.findById(optionId)
                .filter(o -> o.getPoll().getId().equals(pollId))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid poll option"));

        Vote vote = new Vote();
        vote.setPoll(poll);
        vote.setPollOption(option);
        vote.setStudent(student);
        voteRepository.save(vote);

        pollOptionRepository.incrementVoteCount(optionId);
        return getPollResults(pollId);
    }

    @Transactional
    public int autoCloseExpiredPolls() {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        List<Poll> expired = pollRepository.findByStatusAndEndTimeBefore(PollStatus.ACTIVE, now);
        for (Poll poll : expired) {
            poll.setStatus(PollStatus.CLOSED);
            poll.setClosedAt(now);
            pollRepository.save(poll);
        }
        return expired.size();
    }

    public PollResponse toResponse(Poll poll) {
        long totalVotes = poll.getOptions().stream().mapToLong(PollOption::getVoteCount).sum();
        List<PollOptionResponse> optionResponses = poll.getOptions().stream()
                .map(opt -> {
                    double pct = totalVotes > 0 ? Math.round((opt.getVoteCount() * 1000.0) / totalVotes) / 10.0 : 0.0;
                    boolean isWinner = poll.getWinningOptionId() != null && poll.getWinningOptionId().equals(opt.getId());
                    return new PollOptionResponse(
                            opt.getId(),
                            opt.getDishName(),
                            opt.getDescription(),
                            opt.getImageUrl(),
                            opt.getVoteCount(),
                            pct,
                            isWinner
                    );
                })
                .toList();

        return new PollResponse(
                poll.getId(),
                poll.getTitle(),
                poll.getDescription(),
                poll.getStartTime(),
                poll.getEndTime(),
                poll.getStatus(),
                totalVotes,
                poll.getWinningOptionId(),
                poll.getIntroducedDishId(),
                poll.getCreatedAt(),
                poll.getClosedAt(),
                optionResponses
        );
    }
}
