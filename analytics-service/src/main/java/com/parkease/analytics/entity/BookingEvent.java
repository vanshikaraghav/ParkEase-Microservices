package com.parkease.analytics.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking_events", indexes = {
    @Index(name = "idx_lot_id", columnList = "lot_id"),
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_event_type", columnList = "event_type"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
@EntityListeners(AuditingEntityListener.class)
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class BookingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long bookingId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long lotId;

    @Column
    private Long spotId;

    @Column(nullable = false)
    private String eventType;  // BOOKING_CREATED, BOOKING_CANCELLED, CHECKOUT_COMPLETED

    @Column
    private String vehiclePlate;

    @Column
    private String bookingType;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column
    private Long durationMinutes;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
