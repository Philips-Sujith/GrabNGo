package com.grabngo.config;

import com.grabngo.entity.*;
import com.grabngo.repository.*;
import com.grabngo.service.MenuService;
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
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final AdminRepository adminRepository;
    private final UserRepository userRepository;
    private final DishRepository dishRepository;
    private final OrderRepository orderRepository;
    private final PollRepository pollRepository;
    private final PasswordEncoder passwordEncoder;
    private final MenuService menuService;
    private final SlotService slotService;
    private final DemoDataSeeder demoDataSeeder;
    private final Clock canteenClock;

    @Value("${app.canteen.seed-demo-data:true}")
    private boolean seedDemoData;

    @Value("${app.canteen.seed-default-admins:true}")
    private boolean seedDefaultAdmins;

    @Value("${app.canteen.bootstrap-admin.id:}")
    private String bootstrapAdminId;

    @Value("${app.canteen.bootstrap-admin.name:Head Canteen Admin}")
    private String bootstrapAdminName;

    @Value("${app.canteen.bootstrap-admin.mobile:}")
    private String bootstrapAdminMobile;

    @Value("${app.canteen.bootstrap-admin.password:}")
    private String bootstrapAdminPassword;

    public DataInitializer(
            AdminRepository adminRepository,
            UserRepository userRepository,
            DishRepository dishRepository,
            OrderRepository orderRepository,
            PollRepository pollRepository,
            PasswordEncoder passwordEncoder,
            MenuService menuService,
            SlotService slotService,
            DemoDataSeeder demoDataSeeder,
            Clock canteenClock) {
        this.adminRepository = adminRepository;
        this.userRepository = userRepository;
        this.dishRepository = dishRepository;
        this.orderRepository = orderRepository;
        this.pollRepository = pollRepository;
        this.passwordEncoder = passwordEncoder;
        this.menuService = menuService;
        this.slotService = slotService;
        this.demoDataSeeder = demoDataSeeder;
        this.canteenClock = canteenClock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        backfillLegacyRecords();
        seedAdmins();

        if (!seedDemoData) {
            return;
        }

        seedStudents();
        seedDishes();

        LocalDate today = LocalDate.now(canteenClock);
        menuService.ensureDailyMenuForDate(today);
        slotService.ensureSlotsForDate(today);
        seedPolls();
        demoDataSeeder.seedIfEnabled();
    }

    private void backfillLegacyRecords() {
        for (User u : userRepository.findAll()) {
            if (u.getUpdatedAt() == null) {
                u.setActive(true);
                u.setUpdatedAt(u.getCreatedAt() != null ? u.getCreatedAt() : LocalDateTime.now(canteenClock));
                userRepository.save(u);
            }
        }
        for (Dish d : dishRepository.findAll()) {
            if (d.getCreatedAt() == null) {
                d.setActive(true);
                d.setCreatedAt(d.getUpdatedAt() != null ? d.getUpdatedAt() : LocalDateTime.now(canteenClock));
                dishRepository.save(d);
            }
        }
        for (Order o : orderRepository.findAll()) {
            if (o.getSlotLabel() == null && o.getTimeSlot() != null) {
                o.setSlotLabel(o.getTimeSlot().getStartTime() + "–" + o.getTimeSlot().getEndTime());
                o.setAdminStatus(o.getAdminStatus());
                o.setStudentStatus(o.getStudentStatus());
                orderRepository.save(o);
            }
        }
        for (Poll p : pollRepository.findAll()) {
            if (p.getCreatedAt() == null) {
                p.setStatus(p.getEffectiveStatus());
                p.setCreatedAt(LocalDateTime.now(canteenClock));
                if (p.getStartTime() == null) {
                    p.setStartTime(p.getCreatedAt());
                }
                pollRepository.save(p);
            }
        }
    }

    private void seedAdmins() {
        if (bootstrapAdminId != null && !bootstrapAdminId.isBlank()
                && bootstrapAdminPassword != null && !bootstrapAdminPassword.isBlank()
                && !adminRepository.existsByAdminUniqueId(bootstrapAdminId.trim())) {
            Admin bootstrapAdmin = new Admin();
            bootstrapAdmin.setAdminUniqueId(bootstrapAdminId.trim());
            bootstrapAdmin.setName(bootstrapAdminName != null && !bootstrapAdminName.isBlank()
                    ? bootstrapAdminName.trim() : "Head Canteen Admin");
            bootstrapAdmin.setMobileNumber(bootstrapAdminMobile != null && !bootstrapAdminMobile.isBlank()
                    ? bootstrapAdminMobile.trim() : null);
            bootstrapAdmin.setPasswordHash(passwordEncoder.encode(bootstrapAdminPassword));
            bootstrapAdmin.setActive(true);
            adminRepository.save(bootstrapAdmin);
        }

        if (!seedDefaultAdmins) {
            return;
        }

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
        if (!userRepository.existsByRegistrationNumberIgnoreCase("2024CS0104")) {
            userRepository.save(User.builder()
                    .registrationNumber("2024CS0104")
                    .name("Aarav Sharma")
                    .email("student@grabngo.edu")
                    .passwordHash(passwordEncoder.encode("student123"))
                    .role(Role.STUDENT)
                    .phone("9876543210")
                    .active(true)
                    .build());
        }
    }

    private void seedDishes() {
        if (dishRepository.count() > 0) {
            return;
        }

        dishRepository.saveAll(List.of(
                Dish.builder()
                        .name("Masala Dosa")
                        .description("Crispy golden crepe stuffed with spiced potato masala, served with sambar & coconut chutney.")
                        .price(new BigDecimal("65.00"))
                        .imageUrl("https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.VEG)
                        .availability(DishAvailability.AVAILABLE)
                        .remainingQuantity(28)
                        .defaultDailyQuantity(30)
                        .build(),
                Dish.builder()
                        .name("Paneer Tikka Bowl")
                        .description("Char-grilled cottage cheese cubes over jeera rice with mint yogurt drizzle.")
                        .price(new BigDecimal("120.00"))
                        .imageUrl("https://images.unsplash.com/photo-1567188040759-fb8a883dc6d8?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.VEG)
                        .availability(DishAvailability.LOW_QUANTITY)
                        .remainingQuantity(0)
                        .defaultDailyQuantity(25)
                        .build(),
                Dish.builder()
                        .name("Chicken Dum Biryani")
                        .description("Fragrant basmati rice slow-cooked with marinated chicken, saffron, and raita.")
                        .price(new BigDecimal("150.00"))
                        .imageUrl("https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.NON_VEG)
                        .availability(DishAvailability.AVAILABLE)
                        .remainingQuantity(18)
                        .defaultDailyQuantity(25)
                        .build(),
                Dish.builder()
                        .name("Butter Chicken Wrap")
                        .description("Tender chicken tikka tossed in rich makhani sauce wrapped in a warm flaky paratha.")
                        .price(new BigDecimal("110.00"))
                        .imageUrl("https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.NON_VEG)
                        .availability(DishAvailability.LOW_QUANTITY)
                        .remainingQuantity(4)
                        .defaultDailyQuantity(20)
                        .build(),
                Dish.builder()
                        .name("Classic Veg Burger")
                        .description("Crispy herb potato patty with cheddar, lettuce, and tangy house sauce.")
                        .price(new BigDecimal("85.00"))
                        .imageUrl("https://images.unsplash.com/photo-1550547660-d9450f859349?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.VEG)
                        .availability(DishAvailability.AVAILABLE)
                        .remainingQuantity(22)
                        .defaultDailyQuantity(25)
                        .build(),
                Dish.builder()
                        .name("Cold Coffee")
                        .description("Chilled espresso blended with creamy milk and topped with cocoa dust.")
                        .price(new BigDecimal("55.00"))
                        .imageUrl("https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.VEG)
                        .availability(DishAvailability.AVAILABLE)
                        .remainingQuantity(40)
                        .defaultDailyQuantity(40)
                        .build(),
                Dish.builder()
                        .name("Chilli Chicken Noodles")
                        .description("Wok-tossed hakka noodles with spicy crispy chicken strips and bell peppers.")
                        .price(new BigDecimal("135.00"))
                        .imageUrl("https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=800&q=80")
                        .category(DishCategory.NON_VEG)
                        .availability(DishAvailability.FINISHED)
                        .remainingQuantity(0)
                        .defaultDailyQuantity(20)
                        .build()
        ));
    }

    private void seedPolls() {
        if (pollRepository.count() > 0) {
            return;
        }
        Admin creator = adminRepository.findByAdminUniqueIdAndActiveTrue("ADM-001").orElse(null);
        Poll poll = new Poll();
        poll.setTitle("Weekend Special Dish Vote");
        poll.setDescription("Help us pick the new special dish to add to next week's canteen menu!");
        poll.setStatus(PollStatus.ACTIVE);
        poll.setShowResultsAfterVote(true);
        poll.setStartTime(LocalDateTime.now(canteenClock));
        poll.setClosesAt(LocalDateTime.now(canteenClock).plusDays(3));
        poll.setCreatedByAdmin(creator);

        poll.addOption(PollOption.builder()
                .dishName("Korean Cheese Corn Dog")
                .description("Crispy golden mozzarella & sweet corn batter with spicy mayo.")
                .imageUrl("https://images.unsplash.com/photo-1627308595229-7830a5c91f9f?auto=format&fit=crop&w=600&q=80")
                .voteCount(14)
                .build());
        poll.addOption(PollOption.builder()
                .dishName("Peri-Peri Chicken Loaded Fries")
                .description("Crispy fries loaded with peri-peri chicken & melted cheese.")
                .imageUrl("https://images.unsplash.com/photo-1573080496219-bb080dd4f877?auto=format&fit=crop&w=600&q=80")
                .voteCount(21)
                .build());
        poll.addOption(PollOption.builder()
                .dishName("Pav Bhaji Extra Butter")
                .description("Mumbai-style spiced vegetable mash with toasted butter pav.")
                .imageUrl("https://images.unsplash.com/photo-1606491956689-2ea866880c84?auto=format&fit=crop&w=600&q=80")
                .voteCount(19)
                .build());

        pollRepository.save(poll);
    }
}
