package com.parkease.vehicle.dto;

import com.parkease.vehicle.entity.VehicleCategory;
import lombok.*;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class VehicleResponse {
    private Long vehicleId;
    private Long ownerId;
    private String plateNumber;
    private String make;
    private String model;
    private Integer year;
    private VehicleCategory category;
    private String color;
    private String rcNumber;
    private Boolean isEv;
    private Boolean isDefault;
    private Boolean isActive;
    private LocalDateTime createdAt;
}
