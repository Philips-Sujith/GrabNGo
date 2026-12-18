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
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StudentService {

    private static final DateTimeFormatter SLOT_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final UserRepository userRepository;
    private final DishRepository dishRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final OrderRepository orderRepository;
    private final PollRepository pollRepository;
    private final PollOptionRepository pollOptionRepository;
    private final PollVoteRepository pollVoteRepository;
    private final SuggestionRepository suggestionRepository;
    private final OrderIdGeneratorService orderIdGeneratorService;
    private final MenuService menuService;
    private final DtoMapper mapper;
    private final Clock canteenClock;

    @Value("${app.canteen.slot-reservation-minutes:10}")
    private int slotReservationMinutes;

    public StudentService(
            UserRepository userRepository,
            DishRepository dishRepository,
            DailyMenuItemRepository dailyMenuItemRepository,
            TimeSlotRepository timeSlotRepository,
            OrderRepository orderRepository,
            PollRepository pollRepository,
            PollOptionRepository pollOptionRepository,
            PollVoteRepository pollVoteRepository,
            SuggestionRepository suggestionRepository,
            OrderIdGeneratorService orderIdGeneratorService,
            MenuService menuService,
            DtoMapper mapper,
            Clock canteenClock) {
        this.userRepository = userRepository;
        this.dishRepository = dishRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.orderRepository = orderRepository;
        this.pollRepository = pollRepository;
        this.pollOptionRepository = pollOptionRepository;
        this.pollVoteRepository = pollVoteRepository;
        this.suggestionRepository = suggestionRepository;
        this.orderIdGeneratorService = orderIdGeneratorService;
        this.menuService = menuService;
        this.mapper = mapper;
        this.canteenClock = canteenClock;
    }

    @Transactional(readOnly = true)
    public DashboardDto getDashboard(Long studentId) {
        User student = getStudentOrThrow(studentId);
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

    @Transactional
    public CartValidationResponse validateCart(CartValidationRequest request) {
        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);

        List<CartValidationItemDto> validatedItems = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        boolean valid = true;

        for (OrderItemRequest itemReq : request.items()) {
            DailyMenuItem menuItem = resolveMenuItem(today, itemReq.dailyMenuItemId(), itemReq.dishId());
            if (menuItem == null || menuItem.getAvailabilityStatus() == DishAvailability.REMOVED) {
                valid = false;
                errors.add("A dish in your cart is no longer on today's menu.");
                continue;
            }

            boolean purchasable = menuItem.isOrderable();
            String warning = null;
            if (!purchasable) {
                valid = false;
                warning = menuItem.getDishName() + " is currently FINISHED and cannot be ordered.";
                errors.add(warning);
            } else if (menuItem.getAvailabilityStatus() == DishAvailability.LOW_QUANTITY) {
                warning = "Low quantity remaining — ordering is still open.";
            }

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity()));
            if (purchasable) {
                total = total.add(subtotal);
            }

            validatedItems.add(new CartValidationItemDto(
                    menuItem.getDish().getId(),
                    menuItem.getId(),
                    menuItem.getDishName(),
                    menuItem.getPrice(),
                    itemReq.quantity(),
                    subtotal,
                    menuItem.getAvailabilityStatus(),
                    purchasable,
                    warning
            ));
        }

        return new CartValidationResponse(validatedItems, total, valid && !validatedItems.isEmpty(), errors);
    }

    @Transactional
    public OrderDto createOrder(Long studentId, CreateOrderRequest request) {
        User student = getStudentOrThrow(studentId);
        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);

        TimeSlot slot = timeSlotRepository.findByIdForUpdate(request.timeSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SLOT_NOT_FOUND", "Selected time slot not found"));

        if (!Boolean.TRUE.equals(slot.getActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SLOT_INACTIVE", "Selected time slot is no longer active.");
        }

        if (slot.isFull()) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_FULL",
                    "This time slot is full (" + slot.getMaxCapacity() + "/" + slot.getMaxCapacity() + "). Please choose another available slot.");
        }

        Map<Long, Integer> mergedDishQuantities = new LinkedHashMap<>();
        Map<Long, Long> dishToMenuItem = new HashMap<>();
        for (OrderItemRequest item : request.items()) {
            mergedDishQuantities.merge(item.dishId(), item.quantity(), Integer::sum);
            if (item.dailyMenuItemId() != null) {
                dishToMenuItem.put(item.dishId(), item.dailyMenuItemId());
            }
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : mergedDishQuantities.entrySet()) {
            DailyMenuItem menuItem = resolveMenuItem(today, dishToMenuItem.get(entry.getKey()), entry.getKey());
            if (menuItem == null || menuItem.getAvailabilityStatus() == DishAvailability.REMOVED) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DISH_REMOVED",
                        "Dish ID " + entry.getKey() + " is not available on today's menu.");
            }
            if (menuItem.getAvailabilityStatus() == DishAvailability.FINISHED) {
                throw new ApiException(HttpStatus.CONFLICT, "DISH_FINISHED",
                        menuItem.getDishName() + " is marked FINISHED and cannot be ordered.");
            }

            int qty = entry.getValue();
            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(qty));
            totalAmount = totalAmount.add(subtotal);

            orderItems.add(OrderItem.builder()
                    .dish(menuItem.getDish())
                    .dailyMenuItem(menuItem)
                    .dishName(menuItem.getDishName())
                    .unitPrice(menuItem.getPrice())
                    .quantity(qty)
                    .subtotal(subtotal)
                    .build());
        }

        slot.setReservedCount(slot.getReservedCount() + 1);
        timeSlotRepository.save(slot);

        String orderNumber = orderIdGeneratorService.generateNextOrderNumber(today);
        String slotLabel = slot.getStartTime().format(SLOT_FMT) + "–" + slot.getEndTime().format(SLOT_FMT);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .orderDate(today)
                .student(student)
                .timeSlot(slot)
                .slotLabel(slotLabel)
                .totalAmount(totalAmount)
                .status(OrderStatus.PENDING_PAYMENT)
                .adminStatus(AdminOrderStatus.CONFIRMED)
                .studentStatus(StudentOrderStatus.PLACED)
                .paymentStatus(PaymentStatus.PENDING)
                .slotCapacityCounted(false)
                .reservationExpiresAt(LocalDateTime.now(canteenClock).plusMinutes(slotReservationMinutes))
                .build();

        for (OrderItem item : orderItems) {
            item.setOrder(order);
            order.getItems().add(item);
        }

        Order saved = orderRepository.save(order);
        return mapper.toOrderDto(saved);
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(Long studentId, Long orderId) {
        Order order = orderRepository.findByIdAndStudentId(orderId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        return mapper.toOrderDto(order);
    }

    @Transactional(readOnly = true)
    public List<OrderDto> getOrderHistory(Long studentId) {
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .map(mapper::toOrderDto)
                .toList();
    }

    @Transactional
    public OrderAgainResponse prepareOrderAgain(Long studentId, Long orderId) {
        Order order = orderRepository.findByIdAndStudentId(orderId, studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));

        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);

        List<OrderAgainItemDto> orderableItems = new ArrayList<>();
        List<OrderAgainItemDto> unavailableItems = new ArrayList<>();
        BigDecimal recalculatedTotal = BigDecimal.ZERO;

        for (OrderItem item : order.getItems()) {
            Dish dish = item.getDish();
            DailyMenuItem menuItem = dailyMenuItemRepository.findByMenuDateAndDishId(today, dish.getId()).orElse(null);

            if (menuItem == null || !menuItem.isOrderable()) {
                String reason = (menuItem == null || menuItem.getAvailabilityStatus() == DishAvailability.REMOVED)
                        ? "Removed from today's menu"
                        : "Currently marked Finished";
                unavailableItems.add(new OrderAgainItemDto(
                        dish.getId(),
                        menuItem != null ? menuItem.getId() : null,
                        item.getDishName(),
                        menuItem != null ? menuItem.getPrice() : item.getUnitPrice(),
                        item.getQuantity(),
                        BigDecimal.ZERO,
                        dish.getImageUrl(),
                        dish.getCategory(),
                        menuItem != null ? menuItem.getAvailabilityStatus() : DishAvailability.REMOVED,
                        reason
                ));
                continue;
            }

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            recalculatedTotal = recalculatedTotal.add(subtotal);
            orderableItems.add(new OrderAgainItemDto(
                    dish.getId(),
                    menuItem.getId(),
                    menuItem.getDishName(),
                    menuItem.getPrice(),
                    item.getQuantity(),
                    subtotal,
                    menuItem.getImageUrl(),
                    menuItem.getCategory(),
                    menuItem.getAvailabilityStatus(),
                    menuItem.getAvailabilityStatus() == DishAvailability.LOW_QUANTITY
                            ? "Low quantity remaining — still orderable"
                            : null
            ));
        }

        String note = unavailableItems.isEmpty()
                ? "All items are available at current menu prices. Select a new time slot and complete payment."
                : "Some items from your previous order are unavailable and were excluded. Select a new time slot for available items.";

        return new OrderAgainResponse(
                order.getOrderNumber(),
                orderableItems,
                unavailableItems,
                recalculatedTotal,
                note
        );
    }

    @Transactional(readOnly = true)
    public List<PollDto> getActivePolls(Long studentId) {
        User student = getStudentOrThrow(studentId);
        return pollRepository.findByStatusOrderByCreatedAtDesc(PollStatus.ACTIVE).stream()
                .map(poll -> toPollDto(poll, student))
                .toList();
    }

    @Transactional
    public PollDto voteInPoll(Long studentId, Long pollId, Long optionId) {
        User student = getStudentOrThrow(studentId);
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
    public SuggestionDto createSuggestion(Long studentId, SuggestionRequest request) {
        User student = getStudentOrThrow(studentId);
        Dish relatedDish = null;
        String relatedDishName = null;
        if (request.relatedDishId() != null) {
            relatedDish = dishRepository.findById(request.relatedDishId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DISH_NOT_FOUND",
                            "Selected dish was not found."));
            relatedDishName = relatedDish.getName();
        }

        Suggestion saved = suggestionRepository.save(Suggestion.builder()
                .student(student)
                .category(request.category())
                .relatedDish(relatedDish)
                .relatedDishName(relatedDishName)
                .message(request.message().trim())
                .status(SuggestionStatus.SUBMITTED)
                .build());
        return mapper.toSuggestionDto(saved);
    }

    @Transactional(readOnly = true)
    public List<SuggestionDto> getMySuggestions(Long studentId) {
        return suggestionRepository.findByStudentIdOrderByCreatedAtDesc(studentId)
                .stream()
                .map(mapper::toSuggestionDto)
                .toList();
    }

    private User getStudentOrThrow(Long studentId) {
        return userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student account not found"));
    }

    private DailyMenuItem resolveMenuItem(LocalDate today, Long dailyMenuItemId, Long dishId) {
        if (dailyMenuItemId != null) {
            DailyMenuItem byId = dailyMenuItemRepository.findById(dailyMenuItemId).orElse(null);
            if (byId != null) return byId;
        }
        if (dishId != null) {
            return dailyMenuItemRepository.findByMenuDateAndDishId(today, dishId).orElse(null);
        }
        return null;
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
                        o.getDescription(),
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
                poll.getWinningOptionId(),
                options
        );
    }
}
