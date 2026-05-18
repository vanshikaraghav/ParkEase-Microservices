package com.parkease.parkinglot.dto;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpotCountUpdateEvent implements Serializable {

    private Long lotId;
    private Integer delta;          // +1 released, -1 reserved
    private String eventType;       // SPOT_RESERVED | SPOT_RELEASED
    private LocalDateTime timestamp;
}
