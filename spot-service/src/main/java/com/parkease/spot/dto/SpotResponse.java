package com.parkease.spot.dto;

import com.parkease.spot.entity.SpotStatus;
import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpotResponse {
    private Long spotId;
    private Long lotId;
    private String spotNumber;
    private Integer floor;
    private SpotType spotType;
    private VehicleType vehicleType;
    private SpotStatus status;
    private Boolean isHandicapped;
    private Boolean isEVCharging;
    private Double pricePerHour;
    private Long version;
    private LocalDateTime createdAt;
}