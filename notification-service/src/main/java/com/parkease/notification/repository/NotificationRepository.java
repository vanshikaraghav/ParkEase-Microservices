package com.parkease.notification.repository;

import com.parkease.notification.entity.DeliveryStatus;
import com.parkease.notification.entity.Notification;
import com.parkease.notification.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdInOrderByCreatedAtDesc(List<Long> userIds);
    List<Notification> findByDeliveryStatus(DeliveryStatus status);
    List<Notification> findByUserIdAndType(Long userId, NotificationType type);
    long countByUserIdInAndDeliveryStatus(List<Long> userIds, DeliveryStatus status);
}
