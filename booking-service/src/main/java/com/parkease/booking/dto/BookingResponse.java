package com.parkease.booking.dto;

import com.parkease.booking.entity.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class BookingResponse {
    private Long bookingId;
    private Long userId;
    private Long lotId;
    private Long spotId;
    private String vehiclePlate;
    private VehicleTypeRef vehicleType;
    private BookingType bookingType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private BookingStatus status;
    private BigDecimal totalAmount;
    private BigDecimal pricePerHour;
    private String cancellationReason;
    private Long paymentId;
    private LocalDateTime createdAt;
}
