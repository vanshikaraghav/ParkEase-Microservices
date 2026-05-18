package com.parkease.parkinglot.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request body to create a new parking lot")
public class CreateParkingLotRequest {

    @NotBlank(message = "Lot name is required")
    @Size(max = 100)
    @Schema(description = "Unique name of the parking lot", example = "Downtown Central Parking")
    private String name;

    @NotBlank(message = "Address is required")
    @Schema(description = "Street address", example = "123 MG Road")
    private String address;

    @NotBlank(message = "City is required")
    @Schema(example = "Agra")
    private String city;

    @NotBlank(message = "State is required")
    @Schema(example = "Uttar Pradesh")
    private String state;

    @NotBlank(message = "Zip code is required")
    @Schema(example = "282001")
    private String zipCode;

    @Schema(example = "27.1767")
    private Double latitude;

    @Schema(example = "78.0081")
    private Double longitude;

    @NotNull(message = "Total spots is required")
    @Min(value = 1, message = "Total spots must be at least 1")
    @Schema(example = "200")
    private Integer totalSpots;

    @NotNull(message = "Hourly rate is required")
    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Rate per hour in INR", example = "50.00")
    private BigDecimal hourlyRate;

    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Rate per day in INR", example = "400.00")
    private BigDecimal dailyRate;

    @JsonFormat(pattern = "HH:mm")
    @Schema(example = "06:00")
    private LocalTime openingTime;

    @JsonFormat(pattern = "HH:mm")
    @Schema(example = "23:00")
    private LocalTime closingTime;

    @Schema(example = "Spacious multi-level parking near city center")
    private String description;

    @Schema(example = "https://cdn.parkease.com/lots/downtown.jpg")
    private String imageUrl;

    @Builder.Default
    @Schema(example = "false")
    private Boolean hasEvCharging = false;

    @Builder.Default
    @Schema(example = "true")
    private Boolean hasCctv = true;

    @Builder.Default
    @Schema(example = "false")
    private Boolean hasCoveredParking = false;
}
