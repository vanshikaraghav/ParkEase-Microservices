package com.parkease.parkinglot.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.parkease.parkinglot.entity.LotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request body to update an existing parking lot")
public class UpdateParkingLotRequest {

    @Schema(example = "Downtown Central Parking - Updated")
    private String name;

    @Schema(example = "456 New MG Road")
    private String address;

    @Schema(example = "Agra")
    private String city;

    @Schema(example = "Uttar Pradesh")
    private String state;

    @Schema(example = "282001")
    private String zipCode;

    private Double latitude;
    private Double longitude;

    @Min(value = 1)
    @Schema(example = "250")
    private Integer totalSpots;

    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(example = "60.00")
    private BigDecimal hourlyRate;

    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(example = "450.00")
    private BigDecimal dailyRate;

    @Schema(example = "ACTIVE")
    private LotStatus status;

    @JsonFormat(pattern = "HH:mm")
    @Schema(example = "05:00")
    private LocalTime openingTime;

    @JsonFormat(pattern = "HH:mm")
    @Schema(example = "00:00")
    private LocalTime closingTime;

    @Schema(example = "Updated description with new amenities")
    private String description;

    @Schema(example = "https://cdn.parkease.com/lots/updated.jpg")
    private String imageUrl;

    private Boolean hasEvCharging;
    private Boolean hasCctv;
    private Boolean hasCoveredParking;
}
