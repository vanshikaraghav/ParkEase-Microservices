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
@Schema(description = "Bulk-create spots for a lot (generates spotNumbers automatically)")
public class BulkCreateSpotRequest {

    @NotNull
    @Schema(example = "1")
    private Long lotId;

    @NotNull @Min(1)
    @Schema(description = "Number of spots to create", example = "50")
    private Integer count;

    @NotBlank
    @Schema(description = "Section prefix (e.g. 'A' → A-01, A-02, …)", example = "A")
    private String section;

    @NotNull @Min(0)
    @Schema(example = "0")
    private Integer floor;

    @Schema(example = "STANDARD")
    private SpotType type = SpotType.STANDARD;

    @Schema(example = "false")
    private Boolean isCovered = false;

    @Schema(example = "false")
    private Boolean hasEvCharger = false;

    @DecimalMin(value = "0.0", inclusive = false)
    @Schema(description = "Optional rate override for all spots in this batch", example = "50.00")
    private BigDecimal hourlyRate;
}