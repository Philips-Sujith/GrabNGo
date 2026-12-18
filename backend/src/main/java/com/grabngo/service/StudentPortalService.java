package com.grabngo.service;

import com.grabngo.dto.StudentDtos.*;
import com.grabngo.entity.*;
import com.grabngo.entity.enums.*;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StudentPortalService {

    private static final DateTimeFormatter SLOT_TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final StudentRepository studentRepository;
    private final DishRepository dishRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final CanteenOrderRepository orderRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final PollRepository pollRepository;
    private final VoteRepository voteRepository;
    private final SuggestionRepository suggestionRepository;
    private final MenuService menuService;
    private final SlotService slotService;
    private final OrderService orderService;
    private final PasswordEncoder passwordEncoder;
    private final Clock canteenClock;

    @Value("${app.canteen.slot-reservation-minutes:10}")
    private int slotReservationMinutes;

    public StudentPortalService(
            StudentRepository studentRepository,
            DishRepository dishRepository,
            DailyMenuItemRepository dailyMenuItemRepository,
            TimeSlotRepository timeSlotRepository,
            CanteenOrderRepository orderRepository,
            PaymentTransactionRepository transactionRepository,
            PollRepository pollRepository,
            VoteRepository voteRepository,
            SuggestionRepository suggestionRepository,
            MenuService menuService,
            SlotService slotService,
            OrderService orderService,
            PasswordEncoder passwordEncoder,
            Clock canteenClock) {
        this.studentRepository = studentRepository;
        this.dishRepository = dishRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.pollRepository = pollRepository;
        this.voteRepository = voteRepository;
        this.suggestionRepository = suggestionRepository;
        this.menuService = menuService;
        this.slotService = slotService;
        this.orderService = orderService;
        this.passwordEncoder = passwordEncoder;
        this.canteenClock = canteenClock;
    }

    public Student getActiveStudent(String registrationNumber) {
        return studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(registrationNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found"));
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(String registrationNumber) {
        return toProfileResponse(getActiveStudent(registrationNumber));
    }

    @Transactional
    public StudentProfileResponse updateProfile(String registrationNumber, StudentProfileUpdateRequest request) {
        Student student = getActiveStudent(registrationNumber);
        student.setName(request.fullName().trim());
        student.setMobileNumber(request.mobileNumber().trim());

        if (request.email() != null && !request.email().isBlank()) {
            String normalizedEmail = request.email().trim().toLowerCase();
            if (!normalizedEmail.equalsIgnoreCase(student.getEmail())
                    && studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                throw new ApiException(HttpStatus.CONFLICT, "This email address is already in use");
            }
            student.setEmail(normalizedEmail);
        }

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null || request.currentPassword().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is required to set a new password");
            }
            if (!passwordEncoder.matches(request.currentPassword(), student.getPasswordHash())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
            }
            if (request.newPassword().length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters long");
            }
            if (!request.newPassword().equals(request.confirmNewPassword())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "New password and confirmation do not match");
            }
            student.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }

        return toProfileResponse(studentRepository.save(student));
    }

    @Transactional
    public DashboardDto getDashboard(String registrationNumber) {
        Student student = getActiveStudent(registrationNumber);
        List<AdminOrderStatus> activeStatuses = List.of(
                AdminOrderStatus.CONFIRMED,
                AdminOrderStatus.PENDING_PAYMENT,
                AdminOrderStatus.DELIVERED,
                AdminOrderStatus.NOT_DELIVERED
        );
        StudentOrderDto activeOrder = orderRepository
                .findFirstByStudentIdAndAdminStatusInOrderByCreatedAtDesc(student.getId(), activeStatuses)
                .map(this::toStudentOrderDto)
                .orElse(null);

        List<SuggestionResponse> recentSuggestions = suggestionRepository
                .findByStudentIdOrderByCreatedAtDesc(student.getId())
                .stream()
                .limit(5)
                .map(this::toSuggestionResponse)
                .toList();

        return new DashboardDto(toProfileResponse(student), activeOrder, recentSuggestions);
    }

    @Transactional
    public List<DishDto> getMenu(FoodCategory category, String search, String sort) {
        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);
        List<DailyMenuItem> items = dailyMenuItemRepository.findActiveForDate(today);

        var stream = items.stream()
                .filter(d -> category == null || d.getCategory() == category)
                .filter(d -> search == null || search.isBlank()
                        || d.getDishName().toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT))
                        || (d.getDescription() != null && d.getDescription().toLowerCase(Locale.ROOT)
                            .contains(search.trim().toLowerCase(Locale.ROOT))));

        if ("price_asc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(DailyMenuItem::getPrice));
        } else if ("price_desc".equalsIgnoreCase(sort)) {
            stream = stream.sorted(Comparator.comparing(DailyMenuItem::getPrice).reversed());
        }

        return stream.map(this::toDishDto).toList();
    }

    @Transactional(readOnly = true)
    public DishDto getDish(Long id) {
        LocalDate today = LocalDate.now(canteenClock);
        DailyMenuItem item = dailyMenuItemRepository.findById(id)
                .orElseGet(() -> dailyMenuItemRepository.findActiveForDate(today).stream()
                        .filter(d -> d.getDish().getId().equals(id))
                        .findFirst()
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dish not found")));
        if (item.getAvailabilityStatus() == MenuAvailabilityStatus.REMOVED) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Dish not found");
        }
        return toDishDto(item);
    }

    @Transactional(readOnly = true)
    public CartValidationResponse validateCart(CartValidationRequest request) {
        LocalDate today = LocalDate.now(canteenClock);
        List<DailyMenuItem> todayItems = dailyMenuItemRepository.findActiveForDate(today);

        List<CartValidationItemDto> validatedItems = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        boolean valid = true;

        for (OrderItemInput req : request.items()) {
            DailyMenuItem menuItem = resolveDailyMenuItem(req, todayItems);
            if (menuItem == null || menuItem.getAvailabilityStatus() == MenuAvailabilityStatus.REMOVED) {
                valid = false;
                errors.add("A dish in your cart is no longer on today's menu.");
                continue;
            }
            boolean purchasable = menuItem.isOrderableByStudent();
            String warning = null;
            if (!purchasable) {
                valid = false;
                warning = menuItem.getDishName() + " is currently " + menuItem.getAvailabilityStatus() + " and cannot be ordered.";
                errors.add(warning);
            } else if (menuItem.getAvailabilityStatus() == MenuAvailabilityStatus.LOW_QUANTITY) {
                warning = "Low quantity remaining — ordering is still open.";
            }

            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(req.quantity()));
            if (purchasable) {
                total = total.add(subtotal);
            }

            validatedItems.add(new CartValidationItemDto(
                    menuItem.getDish().getId(),
                    menuItem.getId(),
                    menuItem.getDishName(),
                    menuItem.getPrice(),
                    req.quantity(),
                    subtotal,
                    menuItem.getAvailabilityStatus(),
                    purchasable,
                    warning
            ));
        }

        return new CartValidationResponse(validatedItems, total, valid && !validatedItems.isEmpty(), errors);
    }

    @Transactional
    public List<TimeSlotDto> getAvailableSlots(LocalDate requestedDate) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        List<TimeSlot> slots = slotService.ensureSlotsForDate(date);
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);

        return slots.stream()
                .filter(TimeSlot::isActive)
                .filter(s -> s.getSlotDate().isAfter(today)
                        || (s.getSlotDate().equals(today) && s.getEndTime().isAfter(now)))
                .map(s -> {
                    String status = s.isFull() ? "FULL"
                            : (s.getSlotDate().equals(today) && !s.getStartTime().isAfter(now) ? "CURRENT" : "OPEN");
                    return new TimeSlotDto(
                            s.getId(),
                            s.getSlotDate(),
                            s.getStartTime(),
                            s.getEndTime(),
                            s.getStartTime().format(SLOT_TIME_FMT) + " – " + s.getEndTime().format(SLOT_TIME_FMT),
                            s.getMaxCapacity(),
                            s.getEnrolledCount(),
                            s.getReservedCount(),
                            s.getOccupiedCount(),
                            s.getRemainingCapacity(),
                            s.isFull(),
                            status
                    );
                })
                .toList();
    }

    @Transactional
    public StudentOrderDto createPendingOrder(String registrationNumber, CreateStudentOrderRequest request) {
        Student student = getActiveStudent(registrationNumber);
        TimeSlot slot = timeSlotRepository.findById(request.timeSlotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time slot not found"));

        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        if (slot.getSlotDate().isBefore(today)
                || (slot.getSlotDate().equals(today) && !slot.getEndTime().isAfter(now))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book an expired time slot");
        }

        slotService.reservePendingSlotCapacityAtomically(slot.getId());

        List<DailyMenuItem> todayItems = dailyMenuItemRepository.findActiveForDate(today);
        CanteenOrder order = new CanteenOrder();
        order.setOrderTokenId(orderService.generateUniqueDailyOrderId(today));
        order.setStudent(student);
        order.setTimeSlot(slot);
        order.setOrderDate(slot.getSlotDate());
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setAdminStatus(AdminOrderStatus.PENDING_PAYMENT);
        order.setStudentStatus(StudentOrderStatus.PENDING_PAYMENT);
        order.setSlotCapacityCounted(false);
        order.setReservationExpiresAt(LocalDateTime.now(canteenClock).plusMinutes(slotReservationMinutes));

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemInput line : request.items()) {
            DailyMenuItem menuItem = resolveDailyMenuItem(line, todayItems);
            if (menuItem == null || !menuItem.isOrderableByStudent()) {
                String name = menuItem != null ? menuItem.getDishName() : "Requested dish";
                throw new ApiException(HttpStatus.BAD_REQUEST, name + " is currently unavailable");
            }
            OrderItem oi = new OrderItem();
            oi.setDish(menuItem.getDish());
            oi.setDailyMenuItem(menuItem);
            oi.setDishNameSnapshot(menuItem.getDishName());
            oi.setCategorySnapshot(menuItem.getCategory());
            oi.setUnitPriceAtOrder(menuItem.getPrice());
            oi.setQuantity(line.quantity());
            oi.setLineTotal(menuItem.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
            order.addItem(oi);
            total = total.add(oi.getLineTotal());
        }

        order.setTotalAmount(total);
        return toStudentOrderDto(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<StudentOrderDto> getOrderHistory(String registrationNumber) {
        Student student = getActiveStudent(registrationNumber);
        return orderRepository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toStudentOrderDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentOrderDto getOrderById(String registrationNumber, Long orderId) {
        Student student = getActiveStudent(registrationNumber);
        CanteenOrder order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        return toStudentOrderDto(order);
    }

    @Transactional
    public OrderAgainResponse prepareOrderAgain(String registrationNumber, Long orderId) {
        Student student = getActiveStudent(registrationNumber);
        CanteenOrder order = orderRepository.findByIdAndStudentId(orderId, student.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found for your account"));

        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);
        List<DailyMenuItem> todayItems = dailyMenuItemRepository.findActiveForDate(today);

        List<OrderAgainItemDto> orderableItems = new ArrayList<>();
        List<UnavailableOrderItemDto> unavailableItems = new ArrayList<>();
        BigDecimal recalculatedTotal = BigDecimal.ZERO;

        for (OrderItem oldItem : order.getItems()) {
            Long dishId = oldItem.getDish().getId();
            DailyMenuItem currentMenu = todayItems.stream()
                    .filter(d -> d.getDish().getId().equals(dishId))
                    .findFirst()
                    .orElse(null);

            if (currentMenu == null || currentMenu.getAvailabilityStatus() == MenuAvailabilityStatus.REMOVED) {
                unavailableItems.add(new UnavailableOrderItemDto(
                        dishId, oldItem.getDishNameSnapshot(), oldItem.getQuantity(), "Not on today's menu"));
                continue;
            }
            if (!currentMenu.isOrderableByStudent()) {
                unavailableItems.add(new UnavailableOrderItemDto(
                        dishId, currentMenu.getDishName(), oldItem.getQuantity(),
                        "Currently " + currentMenu.getAvailabilityStatus()));
                continue;
            }

            BigDecimal lineTotal = currentMenu.getPrice().multiply(BigDecimal.valueOf(oldItem.getQuantity()));
            recalculatedTotal = recalculatedTotal.add(lineTotal);
            orderableItems.add(new OrderAgainItemDto(
                    dishId,
                    currentMenu.getId(),
                    currentMenu.getDishName(),
                    currentMenu.getCategory(),
                    currentMenu.getPrice(),
                    currentMenu.getAvailabilityStatus(),
                    oldItem.getQuantity(),
                    lineTotal,
                    currentMenu.getImageUrl()
            ));
        }

        String note = unavailableItems.isEmpty()
                ? "All items are available at current menu prices. Select a new time slot and complete payment."
                : "Some items from your previous order are unavailable and were excluded. Select a new time slot and complete payment for the available items.";

        return new OrderAgainResponse(order.getDailyOrderId(), orderableItems, unavailableItems, recalculatedTotal, note);
    }

    @Transactional(readOnly = true)
    public List<StudentPollDto> getActivePolls(String registrationNumber) {
        Student student = getActiveStudent(registrationNumber);
        LocalDateTime now = LocalDateTime.now(canteenClock);
        return pollRepository.findByStatusOrderByCreatedAtDesc(PollStatus.ACTIVE).stream()
                .map(poll -> {
                    Optional<Vote> voteOpt = voteRepository.findByPollIdAndStudentId(poll.getId(), student.getId());
                    boolean open = poll.getStatus() == PollStatus.ACTIVE
                            && !now.isBefore(poll.getStartTime())
                            && !now.isAfter(poll.getEndTime());
                    long totalVotes = poll.getOptions().stream().mapToLong(PollOption::getVoteCount).sum();
                    List<StudentPollOptionDto> opts = poll.getOptions().stream()
                            .map(o -> {
                                double pct = totalVotes > 0 ? Math.round((o.getVoteCount() * 1000.0) / totalVotes) / 10.0 : 0.0;
                                boolean isWinner = poll.getWinningOptionId() != null && poll.getWinningOptionId().equals(o.getId());
                                return new StudentPollOptionDto(
                                        o.getId(), o.getDishName(), o.getDescription(), o.getImageUrl(),
                                        o.getVoteCount(), pct, isWinner);
                            })
                            .toList();
                    return new StudentPollDto(
                            poll.getId(),
                            poll.getTitle(),
                            poll.getDescription(),
                            open,
                            true,
                            poll.getEndTime(),
                            voteOpt.isPresent(),
                            voteOpt.map(v -> v.getPollOption().getId()).orElse(null),
                            poll.getWinningOptionId(),
                            opts
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SuggestionResponse> getMySuggestions(String registrationNumber) {
        Student student = getActiveStudent(registrationNumber);
        return suggestionRepository.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toSuggestionResponse)
                .toList();
    }

    @Transactional
    public SuggestionResponse submitSuggestion(String registrationNumber, SuggestionCreateRequest request) {
        Student student = getActiveStudent(registrationNumber);
        String resolvedDesc = request.description() != null && !request.description().isBlank()
                ? request.description().trim()
                : (request.message() != null ? request.message().trim() : "");
        if (resolvedDesc.length() < 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Description must be at least 5 characters long");
        }

        Dish relatedDish = null;
        String relatedDishName = null;
        if (request.relatedDishId() != null) {
            relatedDish = dishRepository.findById(request.relatedDishId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Selected dish was not found"));
            relatedDishName = relatedDish.getName();
        }

        Suggestion suggestion = new Suggestion();
        suggestion.setStudent(student);
        suggestion.setCategory(request.category());
        suggestion.setRelatedDish(relatedDish);
        suggestion.setRelatedDishName(relatedDishName);
        suggestion.setDescription(resolvedDesc);
        suggestion.setStatus(SuggestionStatus.SUBMITTED);

        return toSuggestionResponse(suggestionRepository.save(suggestion));
    }

    private DailyMenuItem resolveDailyMenuItem(OrderItemInput req, List<DailyMenuItem> todayItems) {
        if (req.dailyMenuItemId() != null) {
            return dailyMenuItemRepository.findById(req.dailyMenuItemId()).orElse(null);
        }
        if (req.dishId() != null) {
            return todayItems.stream()
                    .filter(d -> d.getDish().getId().equals(req.dishId()))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private StudentProfileResponse toProfileResponse(Student s) {
        return new StudentProfileResponse(
                s.getId(),
                s.getRegistrationNumber(),
                s.getName(),
                s.getName(),
                s.getEmail(),
                s.getMobileNumber(),
                "STUDENT",
                s.getCreatedAt()
        );
    }

    private DishDto toDishDto(DailyMenuItem item) {
        return new DishDto(
                item.getDish().getId(),
                item.getId(),
                item.getDishName(),
                item.getDescription(),
                item.getPrice(),
                item.getImageUrl(),
                item.getCategory(),
                item.getAvailabilityStatus(),
                item.getRemainingQuantity(),
                item.isOrderableByStudent()
        );
    }

    private StudentOrderDto toStudentOrderDto(CanteenOrder order) {
        TimeSlot slot = order.getTimeSlot();
        String slotLabel = slot.getStartTime().format(SLOT_TIME_FMT) + " – " + slot.getEndTime().format(SLOT_TIME_FMT);
        var txOpt = transactionRepository.findTopByOrderIdOrderByTransactionTimeDesc(order.getId());

        String displayStatus = switch (order.getStudentStatus()) {
            case PLACED -> "Confirmed";
            case RECEIVED -> "Received";
            case NOT_DELIVERED -> "Not Delivered";
            case CANCELLED -> "Cancelled";
            case PENDING_PAYMENT -> "Pending Payment";
        };

        List<StudentOrderItemDto> items = order.getItems().stream()
                .map(oi -> new StudentOrderItemDto(
                        oi.getDish().getId(),
                        oi.getDailyMenuItem() != null ? oi.getDailyMenuItem().getId() : null,
                        oi.getDishNameSnapshot(),
                        oi.getCategorySnapshot(),
                        oi.getUnitPriceAtOrder(),
                        oi.getQuantity(),
                        oi.getLineTotal()
                ))
                .toList();

        return new StudentOrderDto(
                order.getId(),
                order.getDailyOrderId(),
                order.getDailyOrderId(),
                order.getOrderDate(),
                order.getStudent().getRegistrationNumber(),
                slot.getId(),
                slotLabel,
                slot.getStartTime(),
                slot.getEndTime(),
                order.getTotalAmount(),
                order.getAdminStatus(),
                order.getAdminStatus(),
                order.getStudentStatus(),
                displayStatus,
                order.getPaymentStatus(),
                order.getRazorpayOrderId(),
                txOpt.map(PaymentTransaction::getRazorpayPaymentId).orElse(null),
                txOpt.map(PaymentTransaction::getTransactionReference).orElse(null),
                order.getReservationExpiresAt(),
                order.getCreatedAt(),
                order.getDeliveredAt(),
                items
        );
    }

    private SuggestionResponse toSuggestionResponse(Suggestion s) {
        return new SuggestionResponse(
                s.getId(),
                s.getCategory(),
                s.getCategory().getLabel(),
                s.getRelatedDish() != null ? s.getRelatedDish().getId() : null,
                s.getRelatedDishName(),
                s.getDescription(),
                s.getDescription(),
                s.getStatus(),
                s.getAdminRemarks(),
                s.getCreatedAt(),
                s.getReviewedAt()
        );
    }
}
