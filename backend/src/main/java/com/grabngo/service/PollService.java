package com.grabngo.service;

import com.grabngo.dto.AdminDtos.*;
import com.grabngo.entity.*;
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
    private final AdminRepository adminRepository;
    private final MenuService menuService;
    private final Clock canteenClock;

    public PollService(
            PollRepository pollRepository,
            PollOptionRepository pollOptionRepository,
            AdminRepository adminRepository,
            MenuService menuService,
            Clock canteenClock) {
        this.pollRepository = pollRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.adminRepository = adminRepository;
        this.menuService = menuService;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public PollResponse createPoll(CreatePollRequest request, String adminUniqueId) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_POLL_TIME", "Poll end time must be after start time");
        }
        Admin admin = adminRepository.findByAdminUniqueIdAndActiveTrue(adminUniqueId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "ADMIN_NOT_FOUND", "Admin account not found"));

        Poll poll = new Poll();
        poll.setTitle(request.title().trim());
        poll.setDescription(request.description() != null ? request.description().trim() : null);
        poll.setStartTime(request.startTime());
        poll.setEndTime(request.endTime());
        poll.setStatus(request.publishImmediately() ? PollStatus.ACTIVE : PollStatus.DRAFT);
        poll.setShowResultsAfterVote(true);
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

        return toAdminResponse(pollRepository.save(poll));
    }

    @Transactional(readOnly = true)
    public List<PollResponse> getAllPolls() {
        return pollRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PollResponse> getPublicActivePolls() {
        return pollRepository.findByStatusOrderByCreatedAtDesc(PollStatus.ACTIVE).stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PollResponse getPollResults(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));
        return toAdminResponse(poll);
    }

    @Transactional
    public PollResponse publishPoll(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));
        if (poll.getStatus() == PollStatus.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POLL_CLOSED", "Closed polls cannot be published");
        }
        poll.setStatus(PollStatus.ACTIVE);
        return toAdminResponse(pollRepository.save(poll));
    }

    @Transactional
    public PollResponse closePoll(Long pollId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));
        if (poll.getStatus() == PollStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "POLL_ALREADY_CLOSED", "Poll is already closed");
        }
        poll.setStatus(PollStatus.CLOSED);
        poll.setClosedAt(LocalDateTime.now(canteenClock));
        return toAdminResponse(pollRepository.save(poll));
    }

    @Transactional
    public PollResponse selectWinner(Long pollId, Long winningOptionId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));
        PollOption option = pollOptionRepository.findById(winningOptionId)
                .filter(o -> o.getPoll().getId().equals(pollId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OPTION_NOT_FOUND", "Option not found in this poll"));

        poll.setWinningOptionId(option.getId());
        if (poll.getStatus() != PollStatus.CLOSED) {
            poll.setStatus(PollStatus.CLOSED);
            poll.setClosedAt(LocalDateTime.now(canteenClock));
        }
        return toAdminResponse(pollRepository.save(poll));
    }

    @Transactional
    public MenuItemResponse introduceWinnerToMenu(Long pollId, IntroduceWinnerToMenuRequest request) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));
        if (poll.getIntroducedDishId() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_INTRODUCED", "A winning dish from this poll has already been introduced");
        }

        PollOption winner = pollOptionRepository.findById(request.winningOptionId())
                .filter(o -> o.getPoll().getId().equals(pollId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OPTION_NOT_FOUND", "Option not found in this poll"));

        poll.setWinningOptionId(winner.getId());
        if (poll.getStatus() != PollStatus.CLOSED) {
            poll.setStatus(PollStatus.CLOSED);
            poll.setClosedAt(LocalDateTime.now(canteenClock));
        }

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description()
                : (winner.getDescription() != null ? winner.getDescription() : "Student poll winner!");
        String img = (request.imageUrl() != null && !request.imageUrl().isBlank())
                ? request.imageUrl()
                : winner.getImageUrl();

        MenuItemResponse created = menuService.addDishToDailyMenu(new CreateMenuItemRequest(
                winner.getDishName(),
                desc,
                request.price(),
                request.category(),
                request.initialQuantity(),
                img
        ));

        poll.setIntroducedDishId(created.dishId());
        pollRepository.save(poll);
        return created;
    }

    @Transactional
    public int autoCloseExpiredPolls() {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        List<Poll> expired = pollRepository.findByStatusAndClosesAtBefore(PollStatus.ACTIVE, now);
        for (Poll p : expired) {
            p.setStatus(PollStatus.CLOSED);
            p.setClosedAt(now);
            pollRepository.save(p);
        }
        return expired.size();
    }

    public PollResponse toAdminResponse(Poll poll) {
        long totalVotes = poll.getOptions().stream().mapToLong(o -> o.getVoteCount() != null ? o.getVoteCount() : 0).sum();
        List<PollOptionResponse> optDtos = poll.getOptions().stream()
                .map(opt -> {
                    long vc = opt.getVoteCount() != null ? opt.getVoteCount() : 0;
                    double pct = totalVotes > 0 ? Math.round((vc * 1000.0) / totalVotes) / 10.0 : 0.0;
                    boolean isWinner = poll.getWinningOptionId() != null && poll.getWinningOptionId().equals(opt.getId());
                    return new PollOptionResponse(
                            opt.getId(),
                            opt.getDishName(),
                            opt.getDescription(),
                            opt.getImageUrl(),
                            vc,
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
                poll.getClosesAt(),
                poll.getStatus(),
                totalVotes,
                poll.getWinningOptionId(),
                poll.getIntroducedDishId(),
                poll.getCreatedAt(),
                poll.getClosedAt(),
                optDtos
        );
    }
}
