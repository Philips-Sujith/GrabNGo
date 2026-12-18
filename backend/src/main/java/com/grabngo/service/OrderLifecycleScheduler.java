package com.grabngo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

@Service
@ConditionalOnProperty(value = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class OrderLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderLifecycleScheduler.class);

    private final OrderService orderService;
    private final MenuService menuService;
    private final SlotService slotService;
    private final PollService pollService;
    private final Clock canteenClock;

    public OrderLifecycleScheduler(
            OrderService orderService,
            MenuService menuService,
            SlotService slotService,
            PollService pollService,
            Clock canteenClock) {
        this.orderService = orderService;
        this.menuService = menuService;
        this.slotService = slotService;
        this.pollService = pollService;
        this.canteenClock = canteenClock;
    }

    @Scheduled(fixedDelay = 30000)
    public void processOrderLifecycle() {
        int released = orderService.releaseExpiredPaymentReservations();
        if (released > 0) {
            log.info("Released {} expired payment reservations", released);
        }
        int marked = orderService.markExpiredOrdersAsNotDelivered();
        if (marked > 0) {
            log.info("Marked {} expired uncollected orders as NOT_DELIVERED", marked);
        }
        int closedPolls = pollService.autoCloseExpiredPolls();
        if (closedPolls > 0) {
            log.info("Auto-closed {} expired polls", closedPolls);
        }
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Kolkata")
    public void dailyBusinessDayReset() {
        LocalDate today = LocalDate.now(canteenClock);
        log.info("Running daily business day reset for {}", today);
        menuService.ensureDailyMenuForDate(today);
        slotService.ensureSlotsForDate(today);
    }
}
