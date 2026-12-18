package com.grabngo.controller;

import com.grabngo.dto.MenuItemSummaryDto;
import com.grabngo.entity.TimeSlot;
import com.grabngo.repository.MenuItemRepository;
import com.grabngo.repository.TimeSlotRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lightweight shared read-only catalog endpoints used by Module A (e.g. Suggestion dish selector)
 * and extendable by Module B (Menu & Slot browsing).
 */
@RestController
@RequestMapping("/api")
public class SharedCatalogController {

    private final MenuItemRepository menuItemRepository;
    private final TimeSlotRepository timeSlotRepository;

    public SharedCatalogController(
            MenuItemRepository menuItemRepository,
            TimeSlotRepository timeSlotRepository) {
        this.menuItemRepository = menuItemRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @GetMapping("/menu")
    public ResponseEntity<List<MenuItemSummaryDto>> listMenuItems() {
        List<MenuItemSummaryDto> items = menuItemRepository.findAllByOrderByCategoryAscNameAsc()
                .stream()
                .map(m -> new MenuItemSummaryDto(
                        m.getId(),
                        m.getName(),
                        m.getCategory(),
                        m.getPrice(),
                        m.isAvailable()))
                .toList();
        return ResponseEntity.ok(items);
    }

    @GetMapping("/slots")
    public ResponseEntity<List<TimeSlot>> listActiveSlots() {
        return ResponseEntity.ok(timeSlotRepository.findByActiveTrueOrderByStartTimeAsc());
    }
}
