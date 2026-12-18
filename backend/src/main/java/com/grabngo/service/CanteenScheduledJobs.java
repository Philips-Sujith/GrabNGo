package com.grabngo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
@ConditionalOnProperty(value = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class CanteenScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(CanteenScheduledJobs.class);

    private final OrderService orderService;
    private final MenuService menuService;
    private final SlotService slotService;
    private final PollService pollService;
    private final Clock canteenClock;

    public CanteenScheduledJobs(OrderService orderService,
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

    /**
     * Runs every 30 seconds to mark any uncollected CONFIRMED orders whose time slot
     * has ended as NOT_DELIVERED, and closes any expired active polls.
     */
    @Scheduled(fixedDelay = 30000)
    public void processExpiredSlotsAndPolls() {
        int marked = orderService.markExpiredOrdersAsNotDelivered();
        if (marked > 0) {
            log.info("Marked {} expired uncollected orders as NOT_DELIVERED", marked);
        }
        int released = orderService.releaseExpiredPendingReservations();
        if (released > 0) {
            log.info("Released {} expired pending-payment slot reservations", released);
        }
        int closedPolls = pollService.autoCloseExpiredPolls();
        if (closedPolls > 0) {
            log.info("Auto-closed {} expired polls", closedPolls);
        }
    }

    /**
     * Runs daily at 00:05 Asia/Kolkata (business day reset) to create the fresh daily menu
     * and daily time slots without modifying permanent dishes or historical records.
     */
    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Kolkata")
    public void dailyBusinessDayReset() {
        LocalDate today = LocalDate.now(canteenClock);
        log.info("Running daily business day reset for {}", today);
        menuService.ensureDailyMenuForDate(today);
        slotService.ensureSlotsForDate(today);
    }
}
