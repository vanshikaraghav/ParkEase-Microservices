package com.parkease.vehicle.dto;

import com.parkease.vehicle.entity.VehicleCategory;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class VehicleRequest {
    @NotBlank(message = "Plate number is required")
    @Pattern(regexp = "^[A-Z0-9\\-]{4,15}$", message = "Invalid plate number format")
    private String plateNumber;

    @NotBlank(message = "Make is required")
    private String make;

    @NotBlank(message = "Model is required")
    private String model;

    @NotNull(message = "Year is required")
    @Min(value = 1990) @Max(value = 2030)
    private Integer year;

    @NotNull(message = "Category is required")
    private VehicleCategory category;

    private String color;
    private String rcNumber;
    private Boolean isEv = false;
    private Boolean isDefault = false;
}
