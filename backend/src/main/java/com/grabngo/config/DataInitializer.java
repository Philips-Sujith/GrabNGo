package com.grabngo.config;

import com.grabngo.entity.*;
import com.grabngo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.canteen.seed-demo-data", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DishRepository dishRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final PollRepository pollRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            DishRepository dishRepository,
            TimeSlotRepository timeSlotRepository,
            PollRepository pollRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.dishRepository = dishRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.pollRepository = pollRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(User.builder()
                    .registrationNumber("2024CS0104")
                    .name("Aarav Sharma")
                    .email("student@grabngo.edu")
                    .passwordHash(passwordEncoder.encode("student123"))
                    .role(Role.STUDENT)
                    .phone("9876543210")
                    .build());

            userRepository.save(User.builder()
                    .registrationNumber("ADMIN001")
                    .name("Canteen Admin")
                    .email("admin@grabngo.edu")
                    .passwordHash(passwordEncoder.encode("admin123"))
                    .role(Role.ADMIN)
                    .phone("9876500000")
                    .build());
        }

        if (dishRepository.count() == 0) {
            dishRepository.saveAll(List.of(
                    Dish.builder()
                            .name("Masala Dosa")
                            .description("Crispy golden crepe stuffed with spiced potato masala, served with sambar & coconut chutney.")
                            .price(new BigDecimal("65.00"))
                            .imageUrl("https://images.unsplash.com/photo-1668236543090-82eba5ee5976?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.VEG)
                            .availability(DishAvailability.AVAILABLE)
                            .remainingQuantity(28)
                            .build(),
                    Dish.builder()
                            .name("Paneer Tikka Bowl")
                            .description("Char-grilled cottage cheese cubes over jeera rice with mint yogurt drizzle.")
                            .price(new BigDecimal("120.00"))
                            .imageUrl("https://images.unsplash.com/photo-1567188040759-fb8a883dc6d8?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.VEG)
                            .availability(DishAvailability.LOW_QUANTITY)
                            .remainingQuantity(0)
                            .build(),
                    Dish.builder()
                            .name("Chicken Dum Biryani")
                            .description("Fragrant basmati rice slow-cooked with marinated chicken, saffron, and raita.")
                            .price(new BigDecimal("150.00"))
                            .imageUrl("https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.NON_VEG)
                            .availability(DishAvailability.AVAILABLE)
                            .remainingQuantity(18)
                            .build(),
                    Dish.builder()
                            .name("Butter Chicken Wrap")
                            .description("Tender chicken tikka tossed in rich makhani sauce wrapped in a warm flaky paratha.")
                            .price(new BigDecimal("110.00"))
                            .imageUrl("https://images.unsplash.com/photo-1626700051175-6818013e1d4f?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.NON_VEG)
                            .availability(DishAvailability.LOW_QUANTITY)
                            .remainingQuantity(4)
                            .build(),
                    Dish.builder()
                            .name("Classic Veg Burger")
                            .description("Crispy herb potato patty with cheddar, lettuce, and tangy house sauce.")
                            .price(new BigDecimal("85.00"))
                            .imageUrl("https://images.unsplash.com/photo-1550547660-d9450f859349?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.VEG)
                            .availability(DishAvailability.AVAILABLE)
                            .remainingQuantity(22)
                            .build(),
                    Dish.builder()
                            .name("Cold Coffee")
                            .description("Chilled espresso blended with creamy milk and topped with cocoa dust.")
                            .price(new BigDecimal("55.00"))
                            .imageUrl("https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.VEG)
                            .availability(DishAvailability.AVAILABLE)
                            .remainingQuantity(40)
                            .build(),
                    Dish.builder()
                            .name("Chilli Chicken Noodles")
                            .description("Wok-tossed hakka noodles with spicy crispy chicken strips and bell peppers.")
                            .price(new BigDecimal("135.00"))
                            .imageUrl("https://images.unsplash.com/photo-1585032226651-759b368d7246?auto=format&fit=crop&w=800&q=80")
                            .category(DishCategory.NON_VEG)
                            .availability(DishAvailability.FINISHED)
                            .remainingQuantity(0)
                            .build()
            ));
        }

        LocalDate today = LocalDate.now();
        if (timeSlotRepository.findBySlotDateAndActiveTrueOrderByStartTimeAsc(today).isEmpty()) {
            LocalTime start = LocalTime.of(9, 0);
            LocalTime close = LocalTime.of(17, 0);
            int idx = 0;
            while (start.isBefore(close)) {
                LocalTime end = start.plusMinutes(15);
                int enrolled = switch (idx) {
                    case 0 -> 32;
                    case 1 -> 50; // Full slot example
                    case 2 -> 17;
                    case 12 -> 44;
                    default -> (idx * 7) % 25;
                };
                timeSlotRepository.save(TimeSlot.builder()
                        .slotDate(today)
                        .startTime(start)
                        .endTime(end)
                        .maxCapacity(50)
                        .enrolledCount(enrolled)
                        .reservedCount(0)
                        .active(true)
                        .build());
                start = end;
                idx++;
            }
        }

        if (pollRepository.count() == 0) {
            Poll poll = Poll.builder()
                    .title("Weekend Special Dish Vote")
                    .description("Help us pick the new special dish to add to next week's canteen menu!")
                    .active(true)
                    .showResultsAfterVote(true)
                    .closesAt(LocalDateTime.now().plusDays(3))
                    .build();

            poll.getOptions().addAll(List.of(
                    PollOption.builder()
                            .poll(poll)
                            .dishName("Korean Cheese Corn Dog")
                            .imageUrl("https://images.unsplash.com/photo-1627308595229-7830a5c91f9f?auto=format&fit=crop&w=600&q=80")
                            .voteCount(14)
                            .build(),
                    PollOption.builder()
                            .poll(poll)
                            .dishName("Peri-Peri Chicken Loaded Fries")
                            .imageUrl("https://images.unsplash.com/photo-1573080496219-bb080dd4f877?auto=format&fit=crop&w=600&q=80")
                            .voteCount(21)
                            .build(),
                    PollOption.builder()
                            .poll(poll)
                            .dishName("Pav Bhaji Extra Butter")
                            .imageUrl("https://images.unsplash.com/photo-1606491956689-2ea866880c84?auto=format&fit=crop&w=600&q=80")
                            .voteCount(19)
                            .build()
            ));
            pollRepository.save(poll);
        }
    }
}
