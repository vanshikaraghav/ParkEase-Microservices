package com.parkease.payment.dto;

import com.parkease.payment.entity.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PaymentResponse {
    private Long paymentId;
    private Long bookingId;
    private Long userId;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private String transactionRef;
    private BigDecimal refundAmount;
    private RefundStatus refundStatus;
    private String failureReason;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
}
