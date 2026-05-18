package com.parkease.parkinglot.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalTime;

@Data
public class CreateLotRequest {

    @NotBlank(message = "Lot name is required")
    private String name;

    @NotBlank(message = "Address is required")
    private String address;

    @NotBlank(message = "City is required")
    private String city;

    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0")
    private Double latitude;

    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0")
    private Double longitude;

    @NotNull(message = "Total spots is required")
    @Min(value = 1, message = "Must have at least 1 spot")
    private Integer totalSpots;

    private LocalTime openTime;
    private LocalTime closeTime;
    private String imageUrl;
    private String description;
    private Double pricePerHour;
}
