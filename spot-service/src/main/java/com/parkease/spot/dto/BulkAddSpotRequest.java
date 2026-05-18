package com.parkease.spot.dto;

import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class BulkAddSpotRequest {

    @NotNull
    private Long lotId;

    @NotEmpty(message = "Spots list must not be empty")
    @Valid
    private List<SpotDetail> spots;

    @Data
    public static class SpotDetail {
        @NotNull private SpotType spotType;
        @NotNull private VehicleType vehicleType;
        @NotNull private Integer floor;
        @NotNull private Double pricePerHour;
        private Boolean isHandicapped = false;
        private Boolean isEVCharging = false;
        private Integer count = 1;
    }
}
