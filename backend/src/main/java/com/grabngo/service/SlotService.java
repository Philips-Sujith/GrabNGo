package com.grabngo.service;

import com.grabngo.dto.AdminDtos.*;
import com.grabngo.dto.StudentDtos.TimeSlotDto;
import com.grabngo.entity.CanteenSettings;
import com.grabngo.entity.TimeSlot;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.CanteenSettingsRepository;
import com.grabngo.repository.OrderRepository;
import com.grabngo.repository.TimeSlotRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SlotService {

    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private final TimeSlotRepository timeSlotRepository;
    private final CanteenSettingsRepository settingsRepository;
    private final OrderRepository orderRepository;
    private final DtoMapper mapper;
    private final Clock canteenClock;

    @Value("${app.canteen.default-opening-time:09:00}")
    private String defaultOpeningTime;

    @Value("${app.canteen.default-closing-time:18:00}")
    private String defaultClosingTime;

    @Value("${app.canteen.default-slot-duration-minutes:15}")
    private int defaultSlotDuration;

    @Value("${app.canteen.default-max-slot-capacity:50}")
    private int defaultMaxCapacity;

    @Value("${app.canteen.timezone:Asia/Kolkata}")
    private String defaultTimezone;

    public SlotService(
            TimeSlotRepository timeSlotRepository,
            CanteenSettingsRepository settingsRepository,
            OrderRepository orderRepository,
            DtoMapper mapper,
            Clock canteenClock) {
        this.timeSlotRepository = timeSlotRepository;
        this.settingsRepository = settingsRepository;
        this.orderRepository = orderRepository;
        this.mapper = mapper;
        this.canteenClock = canteenClock;
    }

    @Transactional
    public CanteenSettings getOrCreateSettings() {
        return settingsRepository.findById(1L).orElseGet(() -> {
            CanteenSettings settings = new CanteenSettings();
            settings.setId(1L);
            settings.setOpeningTime(LocalTime.parse(defaultOpeningTime));
            settings.setClosingTime(LocalTime.parse(defaultClosingTime));
            settings.setSlotDurationMinutes(defaultSlotDuration);
            settings.setMaxSlotCapacity(defaultMaxCapacity);
            settings.setTimezone(defaultTimezone);
            return settingsRepository.save(settings);
        });
    }

    @Transactional
    public SlotConfigResponse getConfig() {
        CanteenSettings s = getOrCreateSettings();
        return new SlotConfigResponse(
                s.getOpeningTime(),
                s.getClosingTime(),
                s.getSlotDurationMinutes(),
                s.getMaxSlotCapacity(),
                s.getTimezone()
        );
    }

    @Transactional
    public SlotConfigResponse updateConfig(SlotConfigRequest request) {
        if (!request.closingTime().isAfter(request.openingTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_CONFIG",
                    "Closing time must be after opening time");
        }
        CanteenSettings settings = getOrCreateSettings();
        settings.setOpeningTime(request.openingTime());
        settings.setClosingTime(request.closingTime());
        settings.setSlotDurationMinutes(request.slotDurationMinutes());
        settings.setMaxSlotCapacity(request.maxSlotCapacity());
        settingsRepository.save(settings);

        LocalDate today = LocalDate.now(canteenClock);
        ensureSlotsForDate(today);
        LocalTime now = LocalTime.now(canteenClock);
        for (TimeSlot slot : timeSlotRepository.findBySlotDateOrderByStartTimeAsc(today)) {
            if (slot.getEndTime().isAfter(now) && slot.getOccupiedCount() <= request.maxSlotCapacity()) {
                slot.setMaxCapacity(request.maxSlotCapacity());
                timeSlotRepository.save(slot);
            }
        }
        return getConfig();
    }

    @Transactional
    public List<TimeSlot> ensureSlotsForDate(LocalDate date) {
        CanteenSettings settings = getOrCreateSettings();
        LocalTime cursor = settings.getOpeningTime();
        LocalTime closing = settings.getClosingTime();
        int duration = settings.getSlotDurationMinutes();

        while (cursor.plusMinutes(duration).compareTo(closing) <= 0) {
            LocalTime end = cursor.plusMinutes(duration);
            LocalTime startCapture = cursor;
            timeSlotRepository.findBySlotDateAndStartTime(date, startCapture).orElseGet(() -> {
                TimeSlot slot = new TimeSlot();
                slot.setSlotDate(date);
                slot.setStartTime(startCapture);
                slot.setEndTime(end);
                slot.setMaxCapacity(settings.getMaxSlotCapacity());
                slot.setEnrolledCount(0);
                slot.setReservedCount(0);
                slot.setActive(true);
                return timeSlotRepository.save(slot);
            });
            cursor = end;
        }
        return timeSlotRepository.findBySlotDateOrderByStartTimeAsc(date);
    }

    /**
     * Reconciles a slot's persisted enrolledCount and reservedCount directly from the orders table
     * so displayed occupancy always matches the underlying order records.
     */
    @Transactional
    public TimeSlot reconcileSlotCounts(TimeSlot slot) {
        LocalDateTime now = LocalDateTime.now(canteenClock);
        int enrolled = (int) orderRepository.countActiveEnrolledBySlotId(slot.getId());
        int reserved = (int) orderRepository.countActiveReservedBySlotId(slot.getId(), now);
        if (!Integer.valueOf(enrolled).equals(slot.getEnrolledCount())
                || !Integer.valueOf(reserved).equals(slot.getReservedCount())) {
            slot.setEnrolledCount(enrolled);
            slot.setReservedCount(reserved);
            return timeSlotRepository.save(slot);
        }
        return slot;
    }

    @Transactional
    public List<TimeSlot> reconcileAllSlotsForDate(LocalDate date) {
        List<TimeSlot> slots = ensureSlotsForDate(date);
        return slots.stream().map(this::reconcileSlotCounts).toList();
    }

    @Transactional
    public List<TimeSlotDto> getStudentSlots(LocalDate requestedDate) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        List<TimeSlot> slots = reconcileAllSlotsForDate(date);
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        return slots.stream()
                .filter(s -> Boolean.TRUE.equals(s.getActive()))
                .map(s -> mapper.toTimeSlotDto(s, today, now))
                .toList();
    }

    @Transactional
    public List<TimeSlotResponse> getAdminSlotsForDate(LocalDate requestedDate) {
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(canteenClock);
        List<TimeSlot> slots = reconcileAllSlotsForDate(date);
        LocalDate today = LocalDate.now(canteenClock);
        LocalTime now = LocalTime.now(canteenClock);
        return slots.stream().map(slot -> toAdminResponse(slot, today, now)).toList();
    }

    @Transactional
    public void releaseSlotCapacity(Long slotId) {
        timeSlotRepository.decrementEnrolledCount(slotId);
    }

    public TimeSlotResponse toAdminResponse(TimeSlot slot, LocalDate today, LocalTime now) {
        boolean isCurrent = slot.getSlotDate().equals(today)
                && !slot.getStartTime().isAfter(now)
                && slot.getEndTime().isAfter(now);
        boolean isExpired = slot.getSlotDate().isBefore(today)
                || (slot.getSlotDate().equals(today) && !slot.getEndTime().isAfter(now));

        String status;
        if (isExpired) {
            status = "EXPIRED";
        } else if (slot.isFull()) {
            status = "FULL";
        } else if (isCurrent) {
            status = "CURRENT";
        } else {
            status = "OPEN";
        }

        String label = slot.getStartTime().format(LABEL_FMT) + " – " + slot.getEndTime().format(LABEL_FMT);
        return new TimeSlotResponse(
                slot.getId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                label,
                slot.getEnrolledCount(),
                slot.getReservedCount(),
                slot.getOccupiedCount(),
                slot.getMaxCapacity(),
                slot.getRemainingCapacity(),
                status,
                isCurrent
        );
    }
}
