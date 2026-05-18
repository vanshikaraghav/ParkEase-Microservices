package com.parkease.spot.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "parking_spots",
       indexes = {
           @Index(name = "idx_lot_id", columnList = "lot_id"),
           @Index(name = "idx_lot_status", columnList = "lot_id, status")
       })
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingSpot { 

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long spotId;

    @Column(nullable = false)
    private Long lotId;

    @Column(nullable = false)
    private String spotNumber;

    @Column(nullable = false)
    @Builder.Default
    private Integer floor = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotType spotType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleType vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SpotStatus status = SpotStatus.AVAILABLE;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isHandicapped = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isEVCharging = false;

    @Column(nullable = false)
    private Double pricePerHour;

    // Optimistic locking to prevent double-booking race conditions
    @Version
    private Long version;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;
}