package com.grabngo.controller;

import com.grabngo.dto.OrderAgainResponse;
import com.grabngo.dto.OrderHistoryResponse;
import com.grabngo.security.AuthPrincipal;
import com.grabngo.service.StudentOrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/student/orders")
public class StudentOrderController {

    private final StudentOrderService studentOrderService;

    public StudentOrderController(StudentOrderService studentOrderService) {
        this.studentOrderService = studentOrderService;
    }

    @GetMapping("/history")
    public ResponseEntity<List<OrderHistoryResponse>> getOrderHistory(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return ResponseEntity.ok(studentOrderService.getOrderHistory(principal.getUserId()));
    }

    @PostMapping("/{orderId}/order-again")
    public ResponseEntity<OrderAgainResponse> prepareOrderAgain(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(studentOrderService.prepareOrderAgain(principal.getUserId(), orderId));
    }
}
