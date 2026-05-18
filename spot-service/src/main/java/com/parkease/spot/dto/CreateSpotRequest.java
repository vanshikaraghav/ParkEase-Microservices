package com.parkease.spot.dto;

import com.parkease.spot.entity.SpotType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request to create a single parking spot")
public class CreateSpotRequest {

    @NotNull(message = "Lot ID is required")
    @Schema(example = "1")
    private Long lotId;

    @NotBlank(message = "Spot number is required")
    @Size(max = 20)
    @Schema(example = "A-01")
    private String spotNumber;

    @NotNull(message = "Floor is required")
    @Min(value = 0)
    @Schema(example = "0")
    private Integer floor;

    @Schema(example = "STANDARD")
    private SpotType type = SpotType.STANDARD;

    @Schema(example = "A")
    private String section;

    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Optional rate override (null = use lot default)", example = "60.00")
    private BigDecimal hourlyRate;

    @Schema(example = "false")
    private Boolean isCovered = false;

    @Schema(example = "false")
    private Boolean hasEvCharger = false;
}