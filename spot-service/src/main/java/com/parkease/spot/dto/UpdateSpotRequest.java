package com.parkease.spot.dto;

import com.parkease.spot.entity.SpotStatus;
import com.parkease.spot.entity.SpotType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request to update a parking spot's attributes")
public class UpdateSpotRequest {

    @Schema(example = "STANDARD")
    private SpotType type;

    @Schema(description = "Manual status override (LOT_MANAGER / ADMIN only)", example = "MAINTENANCE")
    private SpotStatus status;

    @Schema(example = "65.00")
    private BigDecimal hourlyRate;

    @Schema(example = "true")
    private Boolean isCovered;

    @Schema(example = "true")
    private Boolean hasEvCharger;

    @Schema(example = "A")
    private String section;
}