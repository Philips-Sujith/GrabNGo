package com.grabngo.controller;

import com.grabngo.dto.AdminDtos.MenuItemResponse;
import com.grabngo.dto.AdminDtos.PollResponse;
import com.grabngo.dto.StudentDtos.TimeSlotDto;
import com.grabngo.entity.DishCategory;
import com.grabngo.service.MenuService;
import com.grabngo.service.PollService;
import com.grabngo.service.SlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final MenuService menuService;
    private final SlotService slotService;
    private final PollService pollService;
    private final Clock canteenClock;

    public PublicController(
            MenuService menuService,
            SlotService slotService,
            PollService pollService,
            Clock canteenClock) {
        this.menuService = menuService;
        this.slotService = slotService;
        this.pollService = pollService;
        this.canteenClock = canteenClock;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "GrabNGo",
                "timestamp", LocalDateTime.now(canteenClock).toString()
        );
    }

    @GetMapping("/menu")
    public List<MenuItemResponse> getPublicMenu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) DishCategory category) {
        return menuService.getPublicStudentMenu(date, category);
    }

    @GetMapping("/slots")
    public List<TimeSlotDto> getPublicSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return slotService.getStudentSlots(date);
    }

    @GetMapping("/polls")
    public List<PollResponse> getActivePolls() {
        return pollService.getPublicActivePolls();
    }
}
