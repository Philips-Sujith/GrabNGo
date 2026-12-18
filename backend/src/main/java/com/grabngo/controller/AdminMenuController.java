package com.grabngo.controller;

import com.grabngo.dto.MenuDtos.CreateMenuItemRequest;
import com.grabngo.dto.MenuDtos.MenuItemResponse;
import com.grabngo.dto.MenuDtos.UpdateAvailabilityRequest;
import com.grabngo.dto.MenuDtos.UpdateMenuItemRequest;
import com.grabngo.entity.enums.FoodCategory;
import com.grabngo.entity.enums.MenuAvailabilityStatus;
import com.grabngo.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/menu")
@PreAuthorize("hasRole('ADMIN')")
public class AdminMenuController {

    private final MenuService menuService;

    public AdminMenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    public ResponseEntity<List<MenuItemResponse>> getDailyMenu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) FoodCategory category,
            @RequestParam(required = false) MenuAvailabilityStatus status,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(menuService.getAdminMenu(date, category, status, search));
    }

    @PostMapping
    public ResponseEntity<MenuItemResponse> addDish(@Valid @RequestBody CreateMenuItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.addDishToDailyMenu(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MenuItemResponse> updateDish(@PathVariable Long id,
                                                       @Valid @RequestBody UpdateMenuItemRequest request) {
        return ResponseEntity.ok(menuService.updateDailyMenuItem(id, request));
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<MenuItemResponse> updateAvailability(@PathVariable Long id,
                                                               @Valid @RequestBody UpdateAvailabilityRequest request) {
        return ResponseEntity.ok(menuService.updateAvailability(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MenuItemResponse> removeFromDailyMenu(@PathVariable Long id) {
        return ResponseEntity.ok(menuService.removeFromDailyMenu(id));
    }

    @PostMapping("/reset")
    public ResponseEntity<List<MenuItemResponse>> resetDailyMenu(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(menuService.resetDailyMenu(date));
    }
}
