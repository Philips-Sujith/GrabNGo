package com.grabngo.config;

import com.grabngo.entity.*;
import com.grabngo.entity.enums.*;
import com.grabngo.repository.*;
import com.grabngo.service.MenuService;
import com.grabngo.service.OrderService;
import com.grabngo.service.SlotService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final DishRepository dishRepository;
    private final DailyMenuItemRepository dailyMenuItemRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final CanteenOrderRepository orderRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final PollRepository pollRepository;
    private final PasswordEncoder passwordEncoder;
    private final MenuService menuService;
    private final SlotService slotService;
    private final OrderService orderService;
    private final Clock canteenClock;

    @Value("${app.canteen.seed-demo-data:true}")
    private boolean seedDemoData;

    public DataInitializer(AdminRepository adminRepository,
                           StudentRepository studentRepository,
                           DishRepository dishRepository,
                           DailyMenuItemRepository dailyMenuItemRepository,
                           TimeSlotRepository timeSlotRepository,
                           CanteenOrderRepository orderRepository,
                           PaymentTransactionRepository transactionRepository,
                           PollRepository pollRepository,
                           PasswordEncoder passwordEncoder,
                           MenuService menuService,
                           SlotService slotService,
                           OrderService orderService,
                           Clock canteenClock) {
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
        this.dishRepository = dishRepository;
        this.dailyMenuItemRepository = dailyMenuItemRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.pollRepository = pollRepository;
        this.passwordEncoder = passwordEncoder;
        this.menuService = menuService;
        this.slotService = slotService;
        this.orderService = orderService;
        this.canteenClock = canteenClock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedAdmins();

        if (!seedDemoData) {
            return;
        }

        seedStudents();
        seedDishesAndDailyMenu();
        LocalDate today = LocalDate.now(canteenClock);
        slotService.ensureSlotsForDate(today);
        seedOrdersAndTransactions(today);
        seedPolls();
    }

    private void seedAdmins() {
        if (!adminRepository.existsByAdminUniqueId("ADM-001")) {
            Admin a1 = new Admin();
            a1.setAdminUniqueId("ADM-001");
            a1.setName("Sujith Nair (Head Manager)");
            a1.setMobileNumber("+91 9876543210");
            a1.setPasswordHash(passwordEncoder.encode("Admin@123"));
            a1.setActive(true);
            adminRepository.save(a1);
        }
        if (!adminRepository.existsByAdminUniqueId("ADM-002")) {
            Admin a2 = new Admin();
            a2.setAdminUniqueId("ADM-002");
            a2.setName("Counter Supervisor");
            a2.setMobileNumber("+91 9876500112");
            a2.setPasswordHash(passwordEncoder.encode("Canteen@123"));
            a2.setActive(true);
            adminRepository.save(a2);
        }
    }

    private void seedStudents() {
        createStudentIfMissing("22BCE1001", "Aarav Sharma", "aarav.sharma@uni.edu", "+91 9123456701");
        createStudentIfMissing("22BCE1042", "Diya Menon", "diya.menon@uni.edu", "+91 9123456702");
        createStudentIfMissing("22EEE1018", "Rohan Verma", "rohan.verma@uni.edu", "+91 9123456703");
        createStudentIfMissing("23MEC1085", "Sneha Iyer", "sneha.iyer@uni.edu", "+91 9123456704");
        createStudentIfMissing("23CSE1120", "Karthik Rao", "karthik.rao@uni.edu", "+91 9123456705");
    }

    private void createStudentIfMissing(String regNo, String name, String email, String mobile) {
        if (!studentRepository.existsByRegistrationNumber(regNo)) {
            Student s = new Student();
            s.setRegistrationNumber(regNo);
            s.setName(name);
            s.setEmail(email);
            s.setMobileNumber(mobile);
            s.setPasswordHash(passwordEncoder.encode("Student@123"));
            s.setActive(true);
            studentRepository.save(s);
        }
    }

    private void seedDishesAndDailyMenu() {
        if (dishRepository.count() == 0) {
            createDish("Masala Dosa", "Crispy fermented crepe stuffed with spiced potato masala, served with sambar and coconut chutney.",
                    new BigDecimal("60.00"), FoodCategory.VEG, 55,
                    "https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=600&q=80");
            createDish("Paneer Butter Masala Bowl", "Creamy tomato-cashew paneer curry served over fragrant jeera rice.",
                    new BigDecimal("120.00"), FoodCategory.VEG, 40,
                    "https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=600&q=80");
            createDish("Chicken Biryani", "Hyderabadi-style aromatic basmati rice layered with marinated spiced chicken and raita.",
                    new BigDecimal("160.00"), FoodCategory.NON_VEG, 45,
                    "https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=600&q=80");
            createDish("Chilli Chicken Noodles", "Wok-tossed Hakka noodles topped with crispy Indo-Chinese chilli chicken.",
                    new BigDecimal("140.00"), FoodCategory.NON_VEG, 30,
                    "https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=600&q=80");
            createDish("Veg Grilled Sandwich", "Double-decker toasted sandwich with spiced veggies, mint chutney, and cheddar.",
                    new BigDecimal("55.00"), FoodCategory.VEG, 4,
                    "https://images.unsplash.com/photo-1528735602780-2552fd46c7af?auto=format&fit=crop&w=600&q=80");
            createDish("Egg Roll", "Flaky paratha wrap filled with double masala omelette, crunchy onions, and tangy sauce.",
                    new BigDecimal("70.00"), FoodCategory.NON_VEG, 0,
                    "https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=600&q=80");
        }
        menuService.ensureDailyMenuForDate(LocalDate.now(canteenClock));
    }

    private void createDish(String name, String desc, BigDecimal price, FoodCategory cat, int qty, String img) {
        Dish d = new Dish();
        d.setName(name);
        d.setDescription(desc);
        d.setPrice(price);
        d.setCategory(cat);
        d.setDefaultDailyQuantity(qty);
        d.setImageUrl(img);
        d.setActive(true);
        dishRepository.save(d);
    }

    private void seedOrdersAndTransactions(LocalDate today) {
        if (orderRepository.count() > 0) {
            return;
        }
        List<TimeSlot> slots = timeSlotRepository.findBySlotDateOrderByStartTimeAsc(today);
        List<DailyMenuItem> items = dailyMenuItemRepository.findByMenuDateOrderByDishNameAsc(today);
        List<Student> students = studentRepository.findAll();
        if (slots.isEmpty() || items.isEmpty() || students.isEmpty()) {
            return;
        }

        LocalTime now = LocalTime.now(canteenClock);
        TimeSlot currentSlot = slots.stream()
                .filter(s -> !s.getStartTime().isAfter(now) && s.getEndTime().isAfter(now))
                .findFirst()
                .orElse(slots.get(Math.min(2, slots.size() - 1)));

        TimeSlot prevSlot = slots.stream()
                .filter(s -> !s.getEndTime().isAfter(now))
                .findFirst()
                .orElse(slots.get(0));

        TimeSlot nextSlot = slots.stream()
                .filter(s -> s.getStartTime().isAfter(now))
                .findFirst()
                .orElse(slots.get(slots.size() - 1));

        DailyMenuItem biryani = items.stream().filter(i -> i.getDishName().contains("Biryani")).findFirst().orElse(items.get(0));
        DailyMenuItem dosa = items.stream().filter(i -> i.getDishName().contains("Dosa")).findFirst().orElse(items.get(0));
        DailyMenuItem paneer = items.stream().filter(i -> i.getDishName().contains("Paneer")).findFirst().orElse(items.get(0));

        // 1. Delivered order in previous/current slot
        createSeedOrder(today, students.get(0), prevSlot, AdminOrderStatus.DELIVERED, StudentOrderStatus.RECEIVED,
                PaymentStatus.PAID, TransactionStatus.SUCCESS, "pay_Rzp9001A",
                List.of(new LineSeed(biryani, 2), new LineSeed(dosa, 1)), LocalDateTime.now(canteenClock).minusMinutes(45));

        // 2. Not delivered order in previous slot (if prevSlot != currentSlot)
        createSeedOrder(today, students.get(1), prevSlot, AdminOrderStatus.NOT_DELIVERED, StudentOrderStatus.NOT_DELIVERED,
                PaymentStatus.PAID, TransactionStatus.SUCCESS, "pay_Rzp9002B",
                List.of(new LineSeed(paneer, 1)), LocalDateTime.now(canteenClock).minusMinutes(40));

        // 3. Current slot confirmed orders ready for pickup verification
        createSeedOrder(today, students.get(2), currentSlot, AdminOrderStatus.CONFIRMED, StudentOrderStatus.PLACED,
                PaymentStatus.PAID, TransactionStatus.SUCCESS, "pay_Rzp9003C",
                List.of(new LineSeed(biryani, 2)), LocalDateTime.now(canteenClock).minusMinutes(8));

        createSeedOrder(today, students.get(3), currentSlot, AdminOrderStatus.CONFIRMED, StudentOrderStatus.PLACED,
                PaymentStatus.PAID, TransactionStatus.SUCCESS, "pay_Rzp9004D",
                List.of(new LineSeed(dosa, 3), new LineSeed(paneer, 1)), LocalDateTime.now(canteenClock).minusMinutes(4));

        // 4. Upcoming slot order
        createSeedOrder(today, students.get(4), nextSlot, AdminOrderStatus.CONFIRMED, StudentOrderStatus.PLACED,
                PaymentStatus.PAID, TransactionStatus.SUCCESS, "pay_Rzp9005E",
                List.of(new LineSeed(biryani, 1), new LineSeed(dosa, 2)), LocalDateTime.now(canteenClock).minusMinutes(2));

        // 5. Failed payment attempt record for Transaction History visibility
        createSeedOrder(today, students.get(0), nextSlot, AdminOrderStatus.CANCELLED, StudentOrderStatus.CANCELLED,
                PaymentStatus.FAILED, TransactionStatus.FAILED, null,
                List.of(new LineSeed(paneer, 1)), LocalDateTime.now(canteenClock).minusMinutes(15));
    }

    private void createSeedOrder(LocalDate date,
                                 Student student,
                                 TimeSlot slot,
                                 AdminOrderStatus adminStatus,
                                 StudentOrderStatus studentStatus,
                                 PaymentStatus paymentStatus,
                                 TransactionStatus txStatus,
                                 String razorpayPayId,
                                 List<LineSeed> lines,
                                 LocalDateTime createdAt) {
        CanteenOrder order = new CanteenOrder();
        order.setDailyOrderId(orderService.generateUniqueDailyOrderId(date));
        order.setStudent(student);
        order.setTimeSlot(slot);
        order.setOrderDate(date);
        order.setAdminStatus(adminStatus);
        order.setStudentStatus(studentStatus);
        order.setPaymentStatus(paymentStatus);
        order.setCreatedAt(createdAt);

        if (adminStatus == AdminOrderStatus.DELIVERED) {
            order.setDeliveredAt(createdAt.plusMinutes(10));
        }
        if (adminStatus == AdminOrderStatus.CANCELLED) {
            order.setCancelledAt(createdAt);
            order.setCancellationReason("Payment authorization failed");
            order.setSlotCapacityCounted(false);
        } else {
            order.setSlotCapacityCounted(true);
            slot.setEnrolledCount(slot.getEnrolledCount() + 1);
            timeSlotRepository.save(slot);
        }

        BigDecimal total = BigDecimal.ZERO;
        for (LineSeed ls : lines) {
            OrderItem oi = new OrderItem();
            oi.setDish(ls.item.getDish());
            oi.setDailyMenuItem(ls.item);
            oi.setDishNameSnapshot(ls.item.getDishName());
            oi.setCategorySnapshot(ls.item.getCategory());
            oi.setUnitPriceAtOrder(ls.item.getPrice());
            oi.setQuantity(ls.qty);
            oi.setLineTotal(ls.item.getPrice().multiply(BigDecimal.valueOf(ls.qty)));
            order.addItem(oi);
            total = total.add(oi.getLineTotal());
        }
        order.setTotalAmount(total);
        CanteenOrder saved = orderRepository.save(order);

        PaymentTransaction tx = new PaymentTransaction();
        tx.setTransactionReference("TXN-" + saved.getDailyOrderId().replace("GNG-", ""));
        tx.setRazorpayOrderId("order_Rzp" + saved.getId());
        tx.setRazorpayPaymentId(razorpayPayId);
        tx.setOrder(saved);
        tx.setStudent(student);
        tx.setAmount(total);
        tx.setStatus(txStatus);
        tx.setPaymentMethod("RAZORPAY");
        if (txStatus == TransactionStatus.FAILED) {
            tx.setFailureReason("UPI transaction timed out at gateway");
        }
        tx.setTransactionTime(createdAt);
        transactionRepository.save(tx);
    }

    private void seedPolls() {
        if (pollRepository.count() > 0) {
            return;
        }
        Admin admin = adminRepository.findByAdminUniqueId("ADM-001").orElse(null);
        LocalDateTime now = LocalDateTime.now(canteenClock);

        Poll activePoll = new Poll();
        activePoll.setTitle("Next Week's Special Combo Vote");
        activePoll.setDescription("Students vote on which new special dish should be introduced next week.");
        activePoll.setStartTime(now.minusHours(4));
        activePoll.setEndTime(now.plusDays(2));
        activePoll.setStatus(PollStatus.ACTIVE);
        activePoll.setCreatedByAdmin(admin);

        PollOption o1 = new PollOption();
        o1.setDishName("Peri-Peri Chicken Wrap");
        o1.setDescription("Char-grilled peri-peri chicken strips with garlic aioli in a toasted tortilla.");
        o1.setVoteCount(42);
        activePoll.addOption(o1);

        PollOption o2 = new PollOption();
        o2.setDishName("Punjabi Chole Bhature");
        o2.setDescription("Spiced chickpea curry paired with two fluffy golden bhature and pickled onions.");
        o2.setVoteCount(58);
        activePoll.addOption(o2);

        PollOption o3 = new PollOption();
        o3.setDishName("Korean Cheese Corn Bowl");
        o3.setDescription("Gochujang-glazed sweet corn with melted mozzarella and crispy rice.");
        o3.setVoteCount(31);
        activePoll.addOption(o3);

        pollRepository.save(activePoll);

        Poll closedPoll = new Poll();
        closedPoll.setTitle("Evening Snack Poll (Completed)");
        closedPoll.setDescription("Choose a quick 4 PM evening snack addition.");
        closedPoll.setStartTime(now.minusDays(3));
        closedPoll.setEndTime(now.minusDays(1));
        closedPoll.setStatus(PollStatus.CLOSED);
        closedPoll.setClosedAt(now.minusDays(1));
        closedPoll.setCreatedByAdmin(admin);

        PollOption c1 = new PollOption();
        c1.setDishName("Samosa Chaat");
        c1.setDescription("Crushed Punjabi samosas topped with yogurt, tamarind, and mint chutneys.");
        c1.setVoteCount(74);
        closedPoll.addOption(c1);

        PollOption c2 = new PollOption();
        c2.setDishName("Vada Pav");
        c2.setDescription("Mumbai-style spicy potato fritter in soft ladi pav with dry garlic chutney.");
        c2.setVoteCount(49);
        closedPoll.addOption(c2);

        pollRepository.save(closedPoll);
    }

    private record LineSeed(DailyMenuItem item, int qty) {}
}
