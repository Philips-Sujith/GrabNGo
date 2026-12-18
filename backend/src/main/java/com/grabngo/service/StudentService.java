package com.grabngo.service;

import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class StudentService {

    private final DishRepository dishRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final OrderRepository orderRepository;
    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    private final PollVoteRepository pollVoteRepository;
    private final SuggestionRepository suggestionRepository;
    private final OrderIdGeneratorService orderIdGeneratorService;
    private final DtoMapper mapper;

    public StudentService(
            DishRepository dishRepository,
            TimeSlotRepository timeSlotRepository,
            OrderRepository orderRepository,
            PollRepository pollRepository,
            PollOptionRepository pollOptionRepository,
            PollVoteRepository pollVoteRepository,
            SuggestionRepository suggestionRepository,
            OrderIdGeneratorService orderIdGeneratorService,
            DtoMapper mapper) {
        this.dishRepository = dishRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.orderRepository = orderRepository;
        this.pollRepository = pollRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.pollVoteRepository = pollVoteRepository;
        this.suggestionRepository = suggestionRepository;
        this.orderIdGeneratorService = orderIdGeneratorService;
        this.mapper = mapper;
    }

    @Value("${app.canteen.slot-reservation-minutes:10}")
    private int slotReservationMinutes;

    @Transactional(readOnly = true)
    public DashboardDto getDashboard(User student) {
        List<OrderStatus> activeStatuses = List.of(
                OrderStatus.CONFIRMED,
                OrderStatus.PENDING_PAYMENT,
                OrderStatus.DELIVERED,
                OrderStatus.NOT_DELIVERED
        );
        OrderDto activeOrder = orderRepository
                .findFirstByStudentIdAndStatusInOrderByCreatedAtDesc(student.getId(), activeStatuses)
                .map(mapper::toOrderDto)
                .orElse(null);

        List<SuggestionDto> suggestions = suggestionRepository
                .findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .limit(5)
                .map(mapper::toSuggestionDto)
                .toList();

        return new DashboardDto(mapper.toUserProfile(student), activeOrder, suggestions);
    }

    @Transactional(readOnly = true)
    public List<DishDto> getMenu(DishCategory category, String search, String sort) {
        List<Dish> dishes = dishRepository.findByAvailabilityNotOrderByNameAsc(DishAvailability.REMOVED);

        var stream = dishes.stream()
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> search == null || search.isBlank()
                        || d.getName().toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT))
                        || (d.getDescription() != null && d.getDescription().toLowerCase(Locale.ROOT)
                            .contains(search.trim().toLowerCase(Locale.ROOT))));

        if ("price_asc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(Dish::getPrice));
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(Dish::getPrice).reversed());
        }

        return stream.map(mapper::toDishDto).toList();
    }

    @Transactional(readOnly = true)
    public DishDto getDish(Long id) {
        Dish dish = dishRepository.findByIdAndAvailabilityNot(id, DishAvailability.REMOVED)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND", "Dish not found"));
        return mapper.toDishDto(dish);
    }

    @Transactional(readOnly = true)
    public CartValidationResponse validateCart(CartValidationRequest request) {
        List<CartValidationItemDto> validatedItems = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        boolean valid = true;

        for (OrderItemRequest itemReq : request.items()) {
            Optional<Dish> optDish = dishRepository.findById(itemReq.dishId());
            if (optDish.isEmpty() || optDish.get().getAvailability() == DishAvailability.REMOVED) {
                valid = false;
                errors.add("A dish in your cart is no longer on the menu.");
                continue;
            }
            Dish dish = optDish.get();
            boolean purchasable = dish.getAvailability() != DishAvailability.FINISHED;
            String warning = null;
            if (!purchasable) {
                valid = false;
                warning = dish.getName() + " is currently FINISHED and cannot be ordered.";
                errors.add(warning);
            } else if (dish.getAvailability() == DishAvailability.LOW_QUANTITY) {
                warning = "Low quantity remaining — ordering is still open.";
            }

            BigDecimal subtotal = dish.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity()));
            if (purchasable) {
                total = total.add(subtotal);
            }

            validatedItems.add(new CartValidationItemDto(
                    dish.getId(),
                    dish.getName(),
                    dish.getPrice(),
                    itemReq.quantity(),
                    subtotal,
                    dish.getAvailability(),
                    purchasable,
                    warning
            ));
        }

        return new CartValidationResponse(validatedItems, total, valid && !validatedItems.isEmpty(), errors);
    }

    @Transactional(readOnly = true)
    public List<TimeSlotDto> getAvailableSlots(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        return timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(targetDate)
                .stream()
                .map(mapper::toTimeSlotDto)
                .toList();
    }

    @Transactional
    public OrderDto createOrder(User student, CreateOrderRequest request) {
        TimeSlot slot = timeSlotRepository.findByIdForUpdate(request.timeSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLOT_NOT_FOUND", "Selected time slot not found"));

        if (!Boolean.TRUE.equals(slot.getActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SLOT_INACTIVE", "Selected time slot is no longer active.");
        }

        if (slot.isFull()) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_FULL",
                    "This time slot is full (" + slot.getMaxCapacity() + "/" + slot.getMaxCapacity() + "). Please choose another available slot.");
        }

        // Merge duplicate dish IDs in request
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            mergedQuantities.merge(item.dishId(), item.quantity(), Integer::sum);
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            Dish dish = dishRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND",
                            "Dish ID " + entry.getKey() + " was not found."));

            if (dish.getAvailability() == DishAvailability.REMOVED) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DISH_REMOVED",
                        dish.getName() + " has been removed from the menu.");
            }
            if (dish.getAvailability() == DishAvailability.FINISHED) {
                throw new ApiException(HttpStatus.CONFLICT, "DISH_FINISHED",
                        dish.getName() + " is marked FINISHED and cannot be ordered.");
            }

            int qty = entry.getValue();
            BigDecimal subtotal = dish.getPrice().multiply(BigDecimal.valueOf(qty));
            totalAmount = totalAmount.add(subtotal);

            orderItems.add(OrderItem.builder()
                    .dish(dish)
                    .dishName(dish.getName())
                    .unitPrice(dish.getPrice())
                    .quantity(qty)
                    .subtotal(subtotal)
                    .build());
        }

        // Reserve 1 slot capacity during payment window
        slot.setReservedCount(slot.getReservedCount() + 1);
        timeSlotRepository.save(slot);

        LocalDate orderDate = LocalDate.now();
        String orderNumber = orderIdGeneratorService.generateNextOrderNumber(orderDate);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .orderDate(orderDate)
                .student(student)
                .timeSlot(slot)
                .totalAmount(totalAmount)
                .status(OrderStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)
                .reservationExpiresAt(LocalDateTime.now().plusMinutes(slotReservationMinutes))
                .build();

        for (OrderItem item : orderItems) {
            item.setOrder(order);
            order.getItems().add(item);
        }

        Order saved = orderRepository.save(order);
        return mapper.toOrderDto(saved);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(User student, Long orderId) {
        Order order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        return mapper.toOrderDto(order);
    }

    @Transactional(readOnly = true)
    public List<PollDto> getActivePolls(User student) {
        return pollRepository.findByActiveTrueOrderByIdDesc().stream()
                .map(poll -> toPollDto(poll, student))
                .toList();
    }

    @Transactional
    public PollDto voteInPoll(User student, Long pollId, Long optionId) {
        Poll poll = pollRepository.findById(pollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POLL_NOT_FOUND", "Poll not found"));

        if (!poll.isOpen()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POLL_CLOSED", "This poll has closed.");
        }

        if (pollVoteRepository.existsByPollIdAndStudentId(pollId, student.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_VOTED", "You have already voted in this poll.");
        }

        PollOption option = pollOptionRepository.findById(optionId)
                .filter(o -> o.getPoll().getId().equals(pollId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "OPTION_NOT_FOUND", "Poll option not found"));

        option.setVoteCount(option.getVoteCount() + 1);
        pollOptionRepository.save(option);

        pollVoteRepository.save(PollVote.builder()
                .poll(poll)
                .option(option)
                .student(student)
                .build());

        return toPollDto(poll, student);
    }

    @Transactional
    public SuggestionDto createSuggestion(User student, SuggestionRequest request) {
        Suggestion saved = suggestionRepository.save(Suggestion.builder()
                .student(student)
                .category(request.category())
                .message(request.message().trim())
                .status("SUBMITTED")
                .build());
        return mapper.toSuggestionDto(saved);
    }

    @Transactional(readOnly = true)
    public List<SuggestionDto> getMySuggestions(User student) {
        return suggestionRepository.findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .map(mapper::toSuggestionDto)
                .toList();
    }

    private PollDto toPollDto(Poll poll, User student) {
        Optional<PollVote> vote = pollVoteRepository.findByPollIdAndStudentId(poll.getId(), student.getId());
        boolean hasVoted = vote.isPresent();
        Long votedOptionId = vote.map(v -> v.getOption().getId()).orElse(null);
        boolean showCounts = hasVoted && Boolean.TRUE.equals(poll.getShowResultsAfterVote());

        List<PollOptionDto> options = poll.getOptions().stream()
                .map(o -> new PollOptionDto(
                        o.getId(),
                        o.getDishName(),
                        o.getImageUrl(),
                        showCounts ? o.getVoteCount() : null
                ))
                .toList();

        return new PollDto(
                poll.getId(),
                poll.getTitle(),
                poll.getDescription(),
                poll.isOpen(),
                Boolean.TRUE.equals(poll.getShowResultsAfterVote()),
                poll.getClosesAt(),
                hasVoted,
                votedOptionId,
                options
        );
    }
}
