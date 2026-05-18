package com.parkease.parkinglot.dto;

import com.parkease.parkinglot.entity.ApprovalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParkingLotResponse {
    private Long lotId;
    private String name;
    private String address;
    private String city;
    private Double latitude;
    private Double longitude;
    private Integer totalSpots;
    private Integer availableSpots;
    private Long managerId;
    private Boolean isOpen;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String imageUrl;
    private ApprovalStatus approvalStatus;
    private String description;
    private Double pricePerHour;
    private Double distanceKm;
    private LocalDateTime createdAt;
}
