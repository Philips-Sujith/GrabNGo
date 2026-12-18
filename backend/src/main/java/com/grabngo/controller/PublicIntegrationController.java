package com.grabngo.controller;

import com.grabngo.dto.MenuDtos.MenuItemResponse;
import com.grabngo.dto.PollDtos.PollResponse;
import com.grabngo.dto.SlotDtos.TimeSlotResponse;
import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.service.MenuService;
import com.grabngo.service.PollService;
import com.grabngo.service.SlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Shared read-only endpoints consumed by the Student Portal so both Admin and Student
 * interfaces always display identical menu items, availability statuses, and slot counts.
 */
@RestController
@RequestMapping("/api/public")
public class PublicIntegrationController {

    private final MenuService menuService;
    private final SlotService slotService;
    private final PollService pollService;
    private final Clock canteenClock;

    public PublicIntegrationController(MenuService menuService,
                                       SlotService slotService,
                                       PollService pollService,
                                       Clock canteenClock) {
        this.menuService = menuService;
        this.slotService = slotService;
        this.pollService = pollService;
        this.canteenClock = canteenClock;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "GrabNGo",
                "timestamp", LocalDateTime.now(canteenClock).toString()
        ));
    }

    @GetMapping("/menu")
    public ResponseEntity<List<MenuItemResponse>> getStudentMenu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) FoodCategory category) {
        return ResponseEntity.ok(menuService.getPublicStudentMenu(date, category));
    }

    @GetMapping("/slots")
    public ResponseEntity<List<TimeSlotResponse>> getStudentSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(slotService.getSlotsForDate(date));
    }

    @GetMapping("/polls")
    public ResponseEntity<List<PollResponse>> getActivePolls() {
        return ResponseEntity.ok(pollService.getActivePollsForStudents());
    }
}
