package com.parkease.spot.dto;

import com.parkease.spot.entity.SpotStatus;
import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpotStateChangeEvent implements Serializable {

    private Long spotId;
    private Long lotId;
    private String spotNumber;
    private SpotStatus previousStatus;
    private SpotStatus newStatus;
    private Long bookingId;
    private String triggeredBy;      // "BOOKING" | "MANUAL" | "SYSTEM"
    private LocalDateTime timestamp;
}