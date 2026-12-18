package com.grabngo;

import com.grabngo.entity.DailyOrderSequence;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.CanteenOrderRepository;
import com.grabngo.repository.DailyOrderSequenceRepository;
import com.grabngo.repository.DailyMenuItemRepository;
import com.grabngo.repository.DailyMenuRepository;
import com.grabngo.repository.DishRepository;
import com.grabngo.repository.PaymentTransactionRepository;
import com.grabngo.repository.PollRepository;
import com.grabngo.repository.StudentRepository;
import com.grabngo.repository.TimeSlotRepository;
import com.grabngo.repository.VoteRepository;
import com.grabngo.service.OrderService;
import com.grabngo.service.SlotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class OrderTokenGenerationTest {

    @Autowired private OrderService orderService;
    @Autowired private DailyOrderSequenceRepository sequenceRepository;
    @Autowired private CanteenOrderRepository orderRepository;
    @Autowired private PaymentTransactionRepository transactionRepository;
    @Autowired private DailyMenuItemRepository dailyMenuItemRepository;
    @Autowired private DailyMenuRepository dailyMenuRepository;
    @Autowired private DishRepository dishRepository;
    @Autowired private TimeSlotRepository timeSlotRepository;
    @Autowired private VoteRepository voteRepository;
    @Autowired private PollRepository pollRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private SlotService slotService;

    @BeforeEach
    void clean() {
        voteRepository.deleteAll();
        pollRepository.deleteAll();
        transactionRepository.deleteAll();
        orderRepository.deleteAll();
        dailyMenuItemRepository.deleteAll();
        dailyMenuRepository.deleteAll();
        dishRepository.deleteAll();
        timeSlotRepository.deleteAll();
        studentRepository.deleteAll();
        sequenceRepository.deleteAll();
    }

    @Test
    void sequentialDailyMonthAndYearRolloverTokensAreEightDigits() {
        LocalDate dec18 = LocalDate.of(2026, 12, 18);
        String t1 = orderService.generateUniqueDailyOrderId(dec18);
        String t2 = orderService.generateUniqueDailyOrderId(dec18);
        assertThat(t1).isEqualTo("18120001").matches("^\\d{8}$");
        assertThat(t2).isEqualTo("18120002").matches("^\\d{8}$");

        // New calendar day resets counter to 0001
        LocalDate dec19 = LocalDate.of(2026, 12, 19);
        assertThat(orderService.generateUniqueDailyOrderId(dec19)).isEqualTo("19120001");

        // Month boundary (30 Nov -> 01 Dec)
        assertThat(orderService.generateUniqueDailyOrderId(LocalDate.of(2026, 11, 30))).isEqualTo("30110001");
        assertThat(orderService.generateUniqueDailyOrderId(LocalDate.of(2026, 12, 1))).isEqualTo("01120001");

        // Year boundary (31 Dec 2026 -> 01 Jan 2027)
        assertThat(orderService.generateUniqueDailyOrderId(LocalDate.of(2026, 12, 31))).isEqualTo("31120001");
        assertThat(orderService.generateUniqueDailyOrderId(LocalDate.of(2027, 1, 1))).isEqualTo("01010001");
    }

    @Test
    void overflowAbove9999ThrowsClearError() {
        LocalDate busyDay = LocalDate.of(2026, 12, 20);
        sequenceRepository.save(new DailyOrderSequence(busyDay, 9998));

        assertThat(orderService.generateUniqueDailyOrderId(busyDay)).isEqualTo("20129999");

        assertThatThrownBy(() -> orderService.generateUniqueDailyOrderId(busyDay))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("9999");
    }

    @Test
    void midnightBoundaryUsesAsiaKolkataDate() {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        // 2026-12-18T18:29:59Z == 2026-12-18T23:59:59+05:30 (still 18 Dec in IST)
        LocalDate beforeMidnightIst = LocalDate.ofInstant(Instant.parse("2026-12-18T18:29:59Z"), ist);
        // 2026-12-18T18:30:00Z == 2026-12-19T00:00:00+05:30 (already 19 Dec in IST)
        LocalDate afterMidnightIst = LocalDate.ofInstant(Instant.parse("2026-12-18T18:30:00Z"), ist);

        assertThat(orderService.generateUniqueDailyOrderId(beforeMidnightIst)).isEqualTo("18120001");
        assertThat(orderService.generateUniqueDailyOrderId(afterMidnightIst)).isEqualTo("19120001");
    }

    @Test
    void concurrentOrderTokenGenerationProducesUniqueSequentialTokens() throws Exception {
        LocalDate date = LocalDate.of(2026, 12, 22);
        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                tasks.add(() -> orderService.generateUniqueDailyOrderId(date));
            }
            List<Future<String>> futures = pool.invokeAll(tasks);
            Set<String> tokens = new HashSet<>();
            for (Future<String> f : futures) {
                String token = f.get();
                assertThat(token).matches("^2212\\d{4}$");
                tokens.add(token);
            }
            assertThat(tokens).hasSize(threads);
        } finally {
            pool.shutdown();
        }
    }
}
