package com.parkease.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.parkease.notification.entity.Notification;
import com.parkease.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notification API", description = "View notification history")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/my")
    @Operation(summary = "Get my notification history")
    public ResponseEntity<List<Notification>> getMyNotifications(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    @GetMapping("/my/pending/count")
    @Operation(summary = "Count unread/pending notifications")
    public ResponseEntity<Map<String, Long>> countPending(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(Map.of("pendingCount", notificationService.countPending(userId)));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "notification-service"));
    }

    @PostMapping("/broadcast")
    @Operation(summary = "Broadcast a notification to users", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> broadcast(
            @RequestHeader("X-User-Id") Long adminId,
            @RequestBody com.parkease.notification.dto.BroadcastRequest request) {
        
        notificationService.sendNotification(
                0L, // 0 represents ALL/Broadcast
                "all@parkease.com", 
                com.parkease.notification.entity.NotificationType.SYSTEM_ALERT, 
                request.getSubject(), 
                request.getMessage(), 
                adminId, 
                "BROADCAST"
        );
        return ResponseEntity.ok(Map.of("message", "Broadcast sent successfully"));
    }
}
