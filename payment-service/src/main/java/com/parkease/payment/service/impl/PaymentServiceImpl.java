package com.parkease.payment.service.impl;

import com.parkease.payment.dto.PaymentRequest;
import com.parkease.payment.dto.PaymentResponse;
import com.parkease.payment.entity.*;
import com.parkease.payment.exception.PaymentNotFoundException;
import com.parkease.payment.exception.PaymentStateException;
import com.parkease.payment.repository.PaymentRepository;
import com.parkease.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.Map;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final RabbitTemplate rabbitTemplate;

    @Override
    @Transactional
    public PaymentResponse processPayment(Long userId, PaymentRequest request) {
        log.info("Processing payment for user {} booking {}", userId, request.getBookingId());

        // Check for duplicate payment
        paymentRepository.findByBookingIdAndStatus(request.getBookingId(), PaymentStatus.SUCCESS)
                .ifPresent(p -> { throw new PaymentStateException("Booking " + request.getBookingId() + " is already paid (paymentId=" + p.getPaymentId() + ")"); });

        String txRef = "PKE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Simulate payment gateway (in production, call real gateway API here)
        Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .userId(userId)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.SUCCESS)
                .transactionRef(txRef)
                .gatewayResponse("Simulated gateway: SUCCESS")
                .processedAt(LocalDateTime.now())
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment {} processed successfully. TxRef: {}", saved.getPaymentId(), txRef);

        try {
            Map<String, Object> event = new HashMap<>();
            event.put("userId", userId);
            event.put("bookingId", request.getBookingId());
            event.put("eventType", "PAYMENT_SUCCESS");
            event.put("amount", request.getAmount());
            rabbitTemplate.convertAndSend("notification.queue", event);
        } catch (Exception e) {
            log.warn("Failed to send payment notification: {}", e.getMessage());
        }

        return mapToResponse(saved);
    }

    @Override
    public PaymentResponse getPaymentById(Long paymentId) {
        return mapToResponse(findOrThrow(paymentId));
    }

    @Override
    public PaymentResponse getPaymentByBookingId(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .map(this::mapToResponse)
                .orElseThrow(() -> new PaymentNotFoundException("No successful payment found for booking: " + bookingId));
    }

    @Override
    public List<PaymentResponse> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PaymentResponse processRefund(Long paymentId, BigDecimal refundAmount) {
        Payment payment = findOrThrow(paymentId);

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new PaymentStateException("Only successful payments can be refunded");
        }
        if (refundAmount.compareTo(payment.getAmount()) > 0) {
            throw new PaymentStateException("Refund amount cannot exceed original payment amount");
        }

        payment.setRefundAmount(refundAmount);
        payment.setRefundStatus(RefundStatus.PROCESSED);
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setProcessedAt(LocalDateTime.now());

        log.info("Refund of {} processed for paymentId {}", refundAmount, paymentId);
        Payment saved = paymentRepository.save(payment);

        try {
            Map<String, Object> event = new HashMap<>();
            event.put("userId", saved.getUserId());
            event.put("bookingId", saved.getBookingId());
            event.put("eventType", "PAYMENT_REFUNDED");
            event.put("amount", refundAmount);
            rabbitTemplate.convertAndSend("notification.queue", event);
        } catch (Exception e) {
            log.warn("Failed to send refund notification: {}", e.getMessage());
        }

        return mapToResponse(saved);
    }

    @Override
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    private Payment findOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentId));
    }

    private PaymentResponse mapToResponse(Payment p) {
        return PaymentResponse.builder()
                .paymentId(p.getPaymentId()).bookingId(p.getBookingId()).userId(p.getUserId())
                .amount(p.getAmount()).paymentMethod(p.getPaymentMethod()).status(p.getStatus())
                .transactionRef(p.getTransactionRef()).refundAmount(p.getRefundAmount())
                .refundStatus(p.getRefundStatus()).failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt()).processedAt(p.getProcessedAt()).build();
    }
}
