package com.grabngo.controller;

import com.grabngo.dto.OrderDtos.OrderResponse;
import com.grabngo.dto.SlotDtos.SlotConfigRequest;
import com.grabngo.dto.SlotDtos.SlotConfigResponse;
import com.grabngo.dto.SlotDtos.TimeSlotResponse;
import com.grabngo.service.OrderService;
import com.grabngo.service.SlotService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/slots")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSlotController {

    private final SlotService slotService;
    private final OrderService orderService;

    public AdminSlotController(SlotService slotService, OrderService orderService) {
        this.slotService = slotService;
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<List<TimeSlotResponse>> getSlots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(slotService.getSlotsForDate(date));
    }

    @GetMapping("/{id}/orders")
    public ResponseEntity<List<OrderResponse>> getSlotOrders(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrdersBySlot(id));
    }

    @GetMapping("/config")
    public ResponseEntity<SlotConfigResponse> getConfig() {
        return ResponseEntity.ok(slotService.getConfig());
    }

    @PutMapping("/config")
    public ResponseEntity<SlotConfigResponse> updateConfig(@Valid @RequestBody SlotConfigRequest request) {
        return ResponseEntity.ok(slotService.updateConfig(request));
    }
}
