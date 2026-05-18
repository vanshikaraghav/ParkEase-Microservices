package com.parkease.payment.service;

import com.parkease.payment.dto.PaymentRequest;
import com.parkease.payment.dto.PaymentResponse;
import com.parkease.payment.entity.*;
import com.parkease.payment.exception.PaymentNotFoundException;
import com.parkease.payment.exception.PaymentStateException;
import com.parkease.payment.repository.PaymentRepository;
import com.parkease.payment.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentServiceImpl Unit Tests")
class PaymentServiceImplTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    // ── fixtures ─────────────────────────────────────────────────────────────
    private static final Long PAYMENT_ID = 100L;
    private static final Long BOOKING_ID = 10L;
    private static final Long USER_ID    = 1L;
    private static final BigDecimal AMOUNT = new BigDecimal("150.00");

    private Payment successPayment;
    private PaymentRequest paymentRequest;

    @BeforeEach
    void setUp() {
        successPayment = Payment.builder()
                .paymentId(PAYMENT_ID)
                .bookingId(BOOKING_ID)
                .userId(USER_ID)
                .amount(AMOUNT)
                .paymentMethod(PaymentMethod.UPI)
                .status(PaymentStatus.SUCCESS)
                .transactionRef("PKE-ABCD1234")
                .gatewayResponse("Simulated gateway: SUCCESS")
                .processedAt(LocalDateTime.now())
                .build();

        paymentRequest = new PaymentRequest();
        paymentRequest.setBookingId(BOOKING_ID);
        paymentRequest.setAmount(AMOUNT);
        paymentRequest.setPaymentMethod(PaymentMethod.UPI);
    }

    // ════════════════════════════════════════════════════════════════════════
    // processPayment
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("processPayment()")
    class ProcessPayment {

        @Test
        @DisplayName("Should process payment, save it and publish notification event")
        void shouldProcessPaymentSuccessfully() {
            when(paymentRepository.findByBookingIdAndStatus(BOOKING_ID, PaymentStatus.SUCCESS))
                    .thenReturn(Optional.empty());
            when(paymentRepository.save(any(Payment.class))).thenReturn(successPayment);

            PaymentResponse response = paymentService.processPayment(USER_ID, paymentRequest);

            assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
            assertThat(response.getBookingId()).isEqualTo(BOOKING_ID);
            assertThat(response.getUserId()).isEqualTo(USER_ID);
            assertThat(response.getAmount()).isEqualByComparingTo(AMOUNT);
            assertThat(response.getTransactionRef()).isNotBlank();
            verify(paymentRepository).save(argThat(p ->
                    p.getUserId().equals(USER_ID) &&
                    p.getBookingId().equals(BOOKING_ID) &&
                    p.getStatus() == PaymentStatus.SUCCESS
            ));
            verify(rabbitTemplate).convertAndSend(eq("notification.queue"), any(Map.class));
        }

        @Test
        @DisplayName("Should throw PaymentStateException when booking is already paid")
        void shouldThrowWhenAlreadyPaid() {
            when(paymentRepository.findByBookingIdAndStatus(BOOKING_ID, PaymentStatus.SUCCESS))
                    .thenReturn(Optional.of(successPayment));

            assertThatThrownBy(() -> paymentService.processPayment(USER_ID, paymentRequest))
                    .isInstanceOf(PaymentStateException.class)
                    .hasMessageContaining("already paid");

            verify(paymentRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should succeed even if RabbitMQ notification fails")
        void shouldSucceedWhenRabbitMQFails() {
            when(paymentRepository.findByBookingIdAndStatus(BOOKING_ID, PaymentStatus.SUCCESS))
                    .thenReturn(Optional.empty());
            when(paymentRepository.save(any(Payment.class))).thenReturn(successPayment);
            doThrow(new RuntimeException("RabbitMQ down"))
                    .when(rabbitTemplate).convertAndSend(eq("notification.queue"), any(Map.class));

            PaymentResponse response = paymentService.processPayment(USER_ID, paymentRequest);

            assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        }

        @Test
        @DisplayName("Should generate unique transaction reference for each payment")
        void shouldGenerateUniqueTransactionRef() {
            when(paymentRepository.findByBookingIdAndStatus(anyLong(), any()))
                    .thenReturn(Optional.empty());
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
                Payment p = inv.getArgument(0);
                p.setPaymentId(PAYMENT_ID);
                return p;
            });

            PaymentResponse r1 = paymentService.processPayment(USER_ID, paymentRequest);
            PaymentResponse r2 = paymentService.processPayment(USER_ID, paymentRequest);

            assertThat(r1.getTransactionRef()).startsWith("PKE-");
            assertThat(r2.getTransactionRef()).startsWith("PKE-");
            // Each should be unique
            assertThat(r1.getTransactionRef()).isNotEqualTo(r2.getTransactionRef());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getPaymentById
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getPaymentById()")
    class GetPaymentById {

        @Test
        @DisplayName("Should return PaymentResponse for existing payment")
        void shouldReturnPayment() {
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));

            PaymentResponse response = paymentService.getPaymentById(PAYMENT_ID);

            assertThat(response.getPaymentId()).isEqualTo(PAYMENT_ID);
            assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        }

        @Test
        @DisplayName("Should throw PaymentNotFoundException for unknown ID")
        void shouldThrowWhenNotFound() {
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> paymentService.getPaymentById(PAYMENT_ID))
                    .isInstanceOf(PaymentNotFoundException.class)
                    .hasMessageContaining(PAYMENT_ID.toString());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getPaymentByBookingId
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getPaymentByBookingId()")
    class GetPaymentByBookingId {

        @Test
        @DisplayName("Should return successful payment for booking")
        void shouldReturnSuccessfulPayment() {
            when(paymentRepository.findByBookingId(BOOKING_ID))
                    .thenReturn(List.of(successPayment));

            PaymentResponse response = paymentService.getPaymentByBookingId(BOOKING_ID);

            assertThat(response.getBookingId()).isEqualTo(BOOKING_ID);
            assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        }

        @Test
        @DisplayName("Should throw PaymentNotFoundException when no successful payment for booking")
        void shouldThrowWhenNoSuccessfulPayment() {
            Payment failedPayment = Payment.builder()
                    .paymentId(200L).bookingId(BOOKING_ID).userId(USER_ID)
                    .amount(AMOUNT).paymentMethod(PaymentMethod.CARD)
                    .status(PaymentStatus.FAILED).build();

            when(paymentRepository.findByBookingId(BOOKING_ID))
                    .thenReturn(List.of(failedPayment));

            assertThatThrownBy(() -> paymentService.getPaymentByBookingId(BOOKING_ID))
                    .isInstanceOf(PaymentNotFoundException.class)
                    .hasMessageContaining("No successful payment");
        }

        @Test
        @DisplayName("Should throw PaymentNotFoundException when no payments exist for booking")
        void shouldThrowWhenNoPaymentsExist() {
            when(paymentRepository.findByBookingId(BOOKING_ID)).thenReturn(List.of());

            assertThatThrownBy(() -> paymentService.getPaymentByBookingId(BOOKING_ID))
                    .isInstanceOf(PaymentNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getPaymentsByUser
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getPaymentsByUser()")
    class GetPaymentsByUser {

        @Test
        @DisplayName("Should return list of payments for user ordered by createdAt desc")
        void shouldReturnPaymentsForUser() {
            Payment anotherPayment = Payment.builder()
                    .paymentId(200L).bookingId(20L).userId(USER_ID)
                    .amount(new BigDecimal("80.00")).paymentMethod(PaymentMethod.CASH)
                    .status(PaymentStatus.SUCCESS).build();

            when(paymentRepository.findByUserIdOrderByCreatedAtDesc(USER_ID))
                    .thenReturn(List.of(successPayment, anotherPayment));

            List<PaymentResponse> result = paymentService.getPaymentsByUser(USER_ID);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).getUserId()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("Should return empty list when user has no payments")
        void shouldReturnEmptyListForUserWithNoPayments() {
            when(paymentRepository.findByUserIdOrderByCreatedAtDesc(USER_ID))
                    .thenReturn(List.of());

            assertThat(paymentService.getPaymentsByUser(USER_ID)).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // processRefund
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("processRefund()")
    class ProcessRefund {

        @Test
        @DisplayName("Should process full refund successfully")
        void shouldProcessFullRefund() {
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

            PaymentResponse response = paymentService.processRefund(PAYMENT_ID, AMOUNT);

            assertThat(response.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
            assertThat(response.getRefundAmount()).isEqualByComparingTo(AMOUNT);
            assertThat(response.getRefundStatus()).isEqualTo(RefundStatus.PROCESSED);
            verify(rabbitTemplate).convertAndSend(eq("notification.queue"), any(Map.class));
        }

        @Test
        @DisplayName("Should process partial refund successfully")
        void shouldProcessPartialRefund() {
            BigDecimal partialRefund = new BigDecimal("75.00");
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

            PaymentResponse response = paymentService.processRefund(PAYMENT_ID, partialRefund);

            assertThat(response.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
            assertThat(response.getRefundAmount()).isEqualByComparingTo(partialRefund);
        }

        @Test
        @DisplayName("Should throw PaymentStateException when refunding non-SUCCESS payment")
        void shouldThrowWhenPaymentNotSuccess() {
            successPayment.setStatus(PaymentStatus.FAILED);
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));

            assertThatThrownBy(() -> paymentService.processRefund(PAYMENT_ID, AMOUNT))
                    .isInstanceOf(PaymentStateException.class)
                    .hasMessageContaining("successful payments");
        }

        @Test
        @DisplayName("Should throw PaymentStateException when refund exceeds original amount")
        void shouldThrowWhenRefundExceedsAmount() {
            BigDecimal excessRefund = AMOUNT.add(new BigDecimal("50.00")); // 200 > 150
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));

            assertThatThrownBy(() -> paymentService.processRefund(PAYMENT_ID, excessRefund))
                    .isInstanceOf(PaymentStateException.class)
                    .hasMessageContaining("cannot exceed");
        }

        @Test
        @DisplayName("Should throw PaymentStateException when refunding REFUNDED payment")
        void shouldThrowWhenAlreadyRefunded() {
            successPayment.setStatus(PaymentStatus.REFUNDED);
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));

            assertThatThrownBy(() -> paymentService.processRefund(PAYMENT_ID, AMOUNT))
                    .isInstanceOf(PaymentStateException.class);
        }

        @Test
        @DisplayName("Should throw PaymentNotFoundException when payment not found")
        void shouldThrowWhenPaymentNotFound() {
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> paymentService.processRefund(PAYMENT_ID, AMOUNT))
                    .isInstanceOf(PaymentNotFoundException.class);
        }

        @Test
        @DisplayName("Should succeed even if refund notification RabbitMQ fails")
        void shouldSucceedWhenRabbitMQFailsOnRefund() {
            when(paymentRepository.findById(PAYMENT_ID)).thenReturn(Optional.of(successPayment));
            when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
            doThrow(new RuntimeException("RabbitMQ down"))
                    .when(rabbitTemplate).convertAndSend(eq("notification.queue"), any(Map.class));

            PaymentResponse response = paymentService.processRefund(PAYMENT_ID, AMOUNT);

            assertThat(response.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getAllPayments
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getAllPayments()")
    class GetAllPayments {

        @Test
        @DisplayName("Should return all payments in the system")
        void shouldReturnAllPayments() {
            Payment anotherPayment = Payment.builder()
                    .paymentId(200L).bookingId(20L).userId(2L)
                    .amount(new BigDecimal("100.00")).paymentMethod(PaymentMethod.CARD)
                    .status(PaymentStatus.SUCCESS).build();

            when(paymentRepository.findAll()).thenReturn(List.of(successPayment, anotherPayment));

            List<PaymentResponse> result = paymentService.getAllPayments();

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("Should return empty list when no payments exist")
        void shouldReturnEmptyWhenNone() {
            when(paymentRepository.findAll()).thenReturn(List.of());

            assertThat(paymentService.getAllPayments()).isEmpty();
        }
    }
}
