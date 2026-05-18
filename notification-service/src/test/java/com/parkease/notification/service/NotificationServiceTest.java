package com.parkease.notification.service;

import com.parkease.notification.entity.DeliveryStatus;
import com.parkease.notification.entity.Notification;
import com.parkease.notification.entity.NotificationType;
import com.parkease.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService Unit Tests")
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private JavaMailSender mailSender;

    @InjectMocks
    private NotificationService notificationService;

    @Nested
    @DisplayName("sendNotification()")
    class SendNotification {

        @Test
        @DisplayName("Should send email and save as SENT")
        void shouldSendEmailAndSave() {
            Notification saved = Notification.builder().build();
            when(notificationRepository.save(any(Notification.class))).thenReturn(saved);

            notificationService.sendNotification(1L, "test@test.com", NotificationType.BOOKING_CREATED,
                    "Subject", "Message", 100L, "BOOKING");

            verify(mailSender).send(any(SimpleMailMessage.class));
            verify(notificationRepository, times(2)).save(any(Notification.class));
            assertThat(saved.getDeliveryStatus()).isEqualTo(DeliveryStatus.SENT);
            assertThat(saved.getSentAt()).isNotNull();
        }

        @Test
        @DisplayName("Should catch exception and save as FAILED")
        void shouldCatchExceptionAndSaveAsFailed() {
            Notification saved = Notification.builder().build();
            when(notificationRepository.save(any(Notification.class))).thenReturn(saved);
            doThrow(new RuntimeException("Mail server down")).when(mailSender).send(any(SimpleMailMessage.class));

            notificationService.sendNotification(1L, "test@test.com", NotificationType.BOOKING_CREATED,
                    "Subject", "Message", 100L, "BOOKING");

            verify(notificationRepository, times(2)).save(any(Notification.class));
            assertThat(saved.getDeliveryStatus()).isEqualTo(DeliveryStatus.FAILED);
            assertThat(saved.getFailureReason()).isEqualTo("Mail server down");
        }
    }

    @Nested
    @DisplayName("getByUser()")
    class GetByUser {

        @Test
        @DisplayName("Should return notifications for user and system (0L)")
        void shouldReturnNotifications() {
            when(notificationRepository.findByUserIdInOrderByCreatedAtDesc(List.of(1L, 0L)))
                    .thenReturn(List.of(new Notification(), new Notification()));

            List<Notification> result = notificationService.getByUser(1L);
            assertThat(result).hasSize(2);
        }
    }

    @Nested
    @DisplayName("countPending()")
    class CountPending {

        @Test
        @DisplayName("Should return count of pending notifications")
        void shouldReturnCount() {
            when(notificationRepository.countByUserIdInAndDeliveryStatus(List.of(1L, 0L), DeliveryStatus.PENDING))
                    .thenReturn(5L);

            long count = notificationService.countPending(1L);
            assertThat(count).isEqualTo(5L);
        }
    }
}
