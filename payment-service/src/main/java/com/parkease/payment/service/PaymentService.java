package com.parkease.payment.service;

import com.parkease.payment.dto.PaymentRequest;
import com.parkease.payment.dto.PaymentResponse;
import java.math.BigDecimal;
import java.util.List;

public interface PaymentService {
    PaymentResponse processPayment(Long userId, PaymentRequest request);
    PaymentResponse getPaymentById(Long paymentId);
    PaymentResponse getPaymentByBookingId(Long bookingId);
    List<PaymentResponse> getPaymentsByUser(Long userId);
    PaymentResponse processRefund(Long paymentId, BigDecimal refundAmount);
    List<PaymentResponse> getAllPayments();
}
