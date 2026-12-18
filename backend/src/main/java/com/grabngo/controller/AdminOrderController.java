package com.grabngo.controller;

import com.grabngo.dto.OrderDtos.CancelOrderRequest;
import com.grabngo.dto.OrderDtos.OrderResponse;
import com.grabngo.dto.OrderDtos.PagedResponse;
import com.grabngo.entity.enums.AdminOrderStatus;
import com.grabngo.service.OrderService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<OrderResponse>> getAllOrders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AdminOrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.getAllOrders(
                search, status, date, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @GetMapping("/current")
    public ResponseEntity<PagedResponse<OrderResponse>> getCurrentSlotOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(orderService.getCurrentSlotOrders(PageRequest.of(page, size)));
    }

    @GetMapping("/previous")
    public ResponseEntity<PagedResponse<OrderResponse>> getPreviousSlotOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(orderService.getPreviousSlotOrders(PageRequest.of(page, size)));
    }

    @GetMapping("/upcoming")
    public ResponseEntity<PagedResponse<OrderResponse>> getUpcomingSlotOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(orderService.getUpcomingSlotOrders(PageRequest.of(page, size)));
    }

    @GetMapping("/search")
    public ResponseEntity<List<OrderResponse>> searchForVerification(@RequestParam String q) {
        return ResponseEntity.ok(orderService.searchForVerification(q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String id) {
        return ResponseEntity.ok(orderService.getOrderByIdOrDailyId(id));
    }

    @PatchMapping("/{id}/deliver")
    public ResponseEntity<OrderResponse> markAsDelivered(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.markAsDelivered(id));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable Long id,
                                                     @RequestBody(required = false) CancelOrderRequest request) {
        String reason = request != null ? request.reason() : null;
        return ResponseEntity.ok(orderService.cancelOrder(id, reason));
    }
}
