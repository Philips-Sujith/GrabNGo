package com.grabngo.config;

import com.grabngo.entity.*;
import com.grabngo.repository.*;
import com.grabngo.service.MenuService;
import com.grabngo.service.OrderIdGeneratorService;
import com.grabngo.service.SlotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DemoDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final DateTimeFormatter SLOT_FMT = DateTimeFormatter.ofPattern("HH:mm");
    public static final String DEMO_TXN_PREFIX = "DEMO-TXN-";
    public static final String DEMO_PAYMENT_METHOD = "DEMO_SEED";

    private final UserRepository userRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final OrderRepository orderRepository;
    private final TransactionRepository transactionRepository;
    private final SuggestionRepository suggestionRepository;
    private final OrderIdGeneratorService orderIdGeneratorService;
    private final MenuService menuService;
    private final SlotService slotService;
    private final PasswordEncoder passwordEncoder;
    private final Clock canteenClock;

    @Value("${app.canteen.seed-realistic-demo:false}")
    private boolean seedRealisticDemo;

    public DemoDataSeeder(
            UserRepository userRepository,
            DailyMenuItemRepository dailyMenuItemRepository,
            TimeSlotRepository timeSlotRepository,
            OrderRepository orderRepository,
            TransactionRepository transactionRepository,
            SuggestionRepository suggestionRepository,
            OrderIdGeneratorService orderIdGeneratorService,
            MenuService menuService,
            SlotService slotService,
            PasswordEncoder passwordEncoder,
            Clock canteenClock) {
        this.userRepository = userRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.suggestionRepository = suggestionRepository;
        this.orderIdGeneratorService = orderIdGeneratorService;
        this.menuService = menuService;
        this.slotService = slotService;
        this.passwordEncoder = passwordEncoder;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public void seedIfEnabled() {
        LocalDate today = LocalDate.now(canteenClock);
        // Always reconcile slot counts from actual orders first so stale counts never persist
        slotService.reconcileAllSlotsForDate(today);

        if (!seedRealisticDemo) {
            return;
        }

        List<User> students = ensureDemoStudents();
        menuService.ensureDailyMenuForDate(today);
        List<DailyMenuItem> orderableMenu = dailyMenuItemRepository.findActiveForDate(today).stream()
                .filter(DailyMenuItem::isOrderable)
                .toList();
        if (orderableMenu.isEmpty() || students.isEmpty()) {
            return;
        }

        seedDemoOrdersAcrossSlots(today, students, orderableMenu);
        slotService.reconcileAllSlotsForDate(today);

        seedDemoSuggestions(students, orderableMenu);
    }

    private List<User> ensureDemoStudents() {
        List<String[]> defs = List.of(
                new String[]{"2024CS0104", "Aarav Sharma", "student@grabngo.edu", "9876543210"},
                new String[]{"2024EC0201", "Priya Patel", "priya.patel@grabngo.edu", "9876543211"},
                new String[]{"2024ME0302", "Rohan Verma", "rohan.verma@grabngo.edu", "9876543212"},
                new String[]{"2024CS0108", "Ananya Iyer", "ananya.iyer@grabngo.edu", "9876543213"},
                new String[]{"2024IT0405", "Karthik Nair", "karthik.nair@grabngo.edu", "9876543214"},
                new String[]{"2024EE0501", "Sneha Reddy", "sneha.reddy@grabngo.edu", "9876543215"},
                new String[]{"2024BT0603", "Vikram Singh", "vikram.singh@grabngo.edu", "9876543216"},
                new String[]{"2024CS0112", "Meera Joshi", "meera.joshi@grabngo.edu", "9876543217"}
        );

        String defaultHash = passwordEncoder.encode("student123");
        List<User> result = new ArrayList<>();
        for (String[] def : defs) {
            User user = userRepository.findByRegistrationNumberIgnoreCase(def[0])
                    .orElseGet(() -> userRepository.save(User.builder()
                            .registrationNumber(def[0])
                            .name(def[1])
                            .email(def[2])
                            .passwordHash(defaultHash)
                            .role(Role.STUDENT)
                            .phone(def[3])
                            .active(true)
                            .build()));
            result.add(user);
        }
        return result;
    }

    private void seedDemoOrdersAcrossSlots(
            LocalDate today,
            List<User> students,
            List<DailyMenuItem> menu) {
        List<TimeSlot> allSlots = timeSlotRepository.findBySlotDateOrderByStartTimeAsc(today);
        if (allSlots.isEmpty()) return;

        LocalTime now = LocalTime.now(canteenClock);
        List<TimeSlot> previousSlots = allSlots.stream()
                .filter(s -> !s.getEndTime().isAfter(now))
                .toList();
        TimeSlot currentSlot = allSlots.stream()
                .filter(s -> !s.getStartTime().isAfter(now) && s.getEndTime().isAfter(now))
                .findFirst()
                .orElse(null);
        List<TimeSlot> upcomingSlots = allSlots.stream()
                .filter(s -> s.getStartTime().isAfter(now))
                .toList();

        int seededCount = 0;
        LocalDateTime nowDt = LocalDateTime.now(canteenClock);

        // 1. Seed varied & full Previous Slots (e.g., 50/50, 42/50, 31/50, 50/50, 23/50, 15/50, 8/50)
        int[][] prevTargets = {
                {1, 50},
                {2, 42},
                {3, 31},
                {5, 50},
                {6, 23},
                {8, 15},
                {10, 8}
        };
        for (int[] entry : prevTargets) {
            int offsetFromEnd = entry[0];
            int target = entry[1];
            if (previousSlots.size() >= offsetFromEnd) {
                TimeSlot slot = previousSlots.get(previousSlots.size() - offsetFromEnd);
                seededCount += seedSlotToTarget(today, slot, target, students, menu, nowDt, "PREV", offsetFromEnd);
            }
        }

        // 2. Seed Current Slot to 23/50 so Section 1 is lively while leaving room for live checkout
        if (currentSlot != null) {
            seededCount += seedSlotToTarget(today, currentSlot, 23, students, menu, nowDt, "CURR", 0);
        }

        // 3. Seed varied & full Upcoming Slots (47/50, 50/50, 31/50, 15/50, 8/50; rest stay 0/50)
        int[][] upTargets = {
                {0, 47},
                {1, 50},
                {2, 31},
                {4, 15},
                {6, 8}
        };
        for (int[] entry : upTargets) {
            int idx = entry[0];
            int target = entry[1];
            if (idx < upcomingSlots.size()) {
                TimeSlot slot = upcomingSlots.get(idx);
                seededCount += seedSlotToTarget(today, slot, target, students, menu, nowDt, "UP", idx + 1);
            }
        }

        if (seededCount > 0) {
            log.info("Seeded {} realistic demo orders across today's slots ({})", seededCount, today);
        }
    }

    private int seedSlotToTarget(
            LocalDate today,
            TimeSlot slot,
            int targetOccupancy,
            List<User> students,
            List<DailyMenuItem> menu,
            LocalDateTime nowDt,
            String phase,
            int slotOffset) {
        long currentActive = orderRepository.countActiveEnrolledBySlotId(slot.getId())
                + orderRepository.countActiveReservedBySlotId(slot.getId(), nowDt);
        int cappedTarget = Math.min(targetOccupancy, slot.getMaxCapacity());
        int needed = Math.max(0, cappedTarget - (int) currentActive);
        if (needed == 0) {
            return 0;
        }

        for (int i = 0; i < needed; i++) {
            OrderStatus status = switch (phase) {
                case "PREV" -> (i % 4 == 3) ? OrderStatus.NOT_DELIVERED : OrderStatus.DELIVERED;
                case "CURR" -> (i % 5 == 0) ? OrderStatus.DELIVERED : OrderStatus.CONFIRMED;
                default -> OrderStatus.CONFIRMED;
            };
            User student = students.get((i + slotOffset) % students.size());
            createDemoOrder(today, slot, student, menu, i + slotOffset * 3, status);
        }
        return needed;
    }

    private void createDemoOrder(
            LocalDate today,
            TimeSlot slot,
            User student,
            List<DailyMenuItem> menu,
            int seedIdx,
            OrderStatus targetStatus) {
        int itemCount = 1 + (seedIdx % 3); // 1 to 3 dishes per order
        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (int j = 0; j < itemCount; j++) {
            DailyMenuItem menuItem = menu.get((seedIdx + j) % menu.size());
            int qty = 1 + ((seedIdx + j) % 2);
            BigDecimal subtotal = menuItem.getPrice().multiply(BigDecimal.valueOf(qty));
            total = total.add(subtotal);

            items.add(OrderItem.builder()
                    .dish(menuItem.getDish())
                    .dailyMenuItem(menuItem)
                    .dishName(menuItem.getDishName())
                    .unitPrice(menuItem.getPrice())
                    .quantity(qty)
                    .subtotal(subtotal)
                    .build());
        }

        String orderNumber = orderIdGeneratorService.generateNextOrderNumber(today);
        String slotLabel = slot.getStartTime().format(SLOT_FMT) + "–" + slot.getEndTime().format(SLOT_FMT);
        String txnRef = DEMO_TXN_PREFIX + orderNumber + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String rzpOrderId = "order_demo_" + orderNumber;

        AdminOrderStatus adminStatus = switch (targetStatus) {
            case DELIVERED -> AdminOrderStatus.DELIVERED;
            case NOT_DELIVERED -> AdminOrderStatus.NOT_DELIVERED;
            case CANCELLED -> AdminOrderStatus.CANCELLED;
            default -> AdminOrderStatus.CONFIRMED;
        };
        StudentOrderStatus studentStatus = switch (targetStatus) {
            case PENDING_PAYMENT -> StudentOrderStatus.PLACED;
            case CONFIRMED -> StudentOrderStatus.CONFIRMED;
            case DELIVERED -> StudentOrderStatus.RECEIVED;
            case NOT_DELIVERED -> StudentOrderStatus.NOT_DELIVERED;
            case CANCELLED -> StudentOrderStatus.CANCELLED;
        };
        PaymentStatus paymentStatus = switch (targetStatus) {
            case PENDING_PAYMENT -> PaymentStatus.PENDING;
            case CANCELLED -> PaymentStatus.REFUND_PENDING;
            default -> PaymentStatus.PAID;
        };

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .orderDate(today)
                .student(student)
                .timeSlot(slot)
                .slotLabel(slotLabel)
                .totalAmount(total)
                .status(targetStatus)
                .adminStatus(adminStatus)
                .studentStatus(studentStatus)
                .paymentStatus(paymentStatus)
                .razorpayOrderId(rzpOrderId)
                .transactionReference(txnRef)
                .slotCapacityCounted(targetStatus != OrderStatus.CANCELLED && targetStatus != OrderStatus.PENDING_PAYMENT)
                .reservationExpiresAt(targetStatus == OrderStatus.PENDING_PAYMENT
                        ? LocalDateTime.now(canteenClock).plusMinutes(10)
                        : null)
                .build();

        if (targetStatus == OrderStatus.DELIVERED) {
            order.setDeliveredAt(LocalDateTime.now(canteenClock).minusMinutes(15));
        } else if (targetStatus == OrderStatus.CANCELLED) {
            order.setCancelledAt(LocalDateTime.now(canteenClock).minusMinutes(10));
            order.setCancellationReason("Demo cancelled order");
        }

        for (OrderItem item : items) {
            item.setOrder(order);
            order.getItems().add(item);
        }

        Order savedOrder = orderRepository.save(order);

        TransactionStatus txnStatus = switch (targetStatus) {
            case PENDING_PAYMENT -> TransactionStatus.INITIATED;
            case CANCELLED -> TransactionStatus.FAILED;
            default -> TransactionStatus.SUCCESS;
        };

        transactionRepository.save(Transaction.builder()
                .internalTransactionId(txnRef)
                .razorpayOrderId(rzpOrderId)
                .razorpayPaymentId(txnStatus == TransactionStatus.SUCCESS ? "pay_demo_" + orderNumber : null)
                .order(savedOrder)
                .studentRegistrationNumber(student.getRegistrationNumber())
                .studentName(student.getName())
                .amount(total)
                .status(txnStatus)
                .paymentMethod(DEMO_PAYMENT_METHOD)
                .failureReason(txnStatus == TransactionStatus.FAILED ? "Demo order cancelled" : null)
                .build());
    }

    private void seedDemoSuggestions(List<User> students, List<DailyMenuItem> menu) {
        if (suggestionRepository.count() > 0) return;

        DailyMenuItem sampleDish = menu.get(0);
        suggestionRepository.saveAll(List.of(
                Suggestion.builder()
                        .student(students.get(0))
                        .category(SuggestionCategory.FOOD_QUALITY)
                        .relatedDish(sampleDish.getDish())
                        .relatedDishName(sampleDish.getDishName())
                        .message("Masala Dosa crispiness was great today, extra coconut chutney would make it even better!")
                        .status(SuggestionStatus.REVIEWED)
                        .build(),
                Suggestion.builder()
                        .student(students.get(1))
                        .category(SuggestionCategory.NEW_DISHES)
                        .message("Could we add Masala Maggi or Mango Lassi to the afternoon snack slots?")
                        .status(SuggestionStatus.SUBMITTED)
                        .build(),
                Suggestion.builder()
                        .student(students.get(2))
                        .category(SuggestionCategory.CANTEEN_SERVICES)
                        .message("Pickup token display near Counter 2 helped clear the 12:30 PM rush quickly.")
                        .status(SuggestionStatus.RESOLVED)
                        .build()
        ));
    }
}
