package com.parkease.payment.controller;

import com.parkease.payment.dto.PaymentRequest;
import com.parkease.payment.dto.PaymentResponse;
import com.parkease.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment API", description = "Payment processing and refunds")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Process payment for a booking", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<PaymentResponse> processPayment(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.processPayment(userId, request));
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get payment by ID", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<PaymentResponse> getPaymentById(@PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.getPaymentById(paymentId));
    }

    @GetMapping("/booking/{bookingId}")
    @Operation(summary = "Get payment by booking ID", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<PaymentResponse> getPaymentByBooking(@PathVariable Long bookingId) {
        return ResponseEntity.ok(paymentService.getPaymentByBookingId(bookingId));
    }

    @GetMapping("/my")
    @Operation(summary = "Get current user payment history", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<PaymentResponse>> getMyPayments(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }

    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Process refund for a payment (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<PaymentResponse> processRefund(
            @PathVariable Long paymentId,
            @RequestParam BigDecimal refundAmount) {
        return ResponseEntity.ok(paymentService.processRefund(paymentId, refundAmount));
    }

    @GetMapping
    @Operation(summary = "Get all payments (ADMIN)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<PaymentResponse>> getAllPayments() {
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "payment-service"));
    }
}
