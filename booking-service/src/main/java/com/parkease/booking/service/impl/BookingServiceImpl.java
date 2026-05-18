package com.parkease.booking.service.impl;

import com.parkease.booking.client.ParkingLotClient;
import com.parkease.booking.client.SpotClient;
import com.parkease.booking.dto.*;
import com.parkease.booking.entity.*;
import com.parkease.booking.events.*;
import com.parkease.booking.exception.BookingNotFoundException;
import com.parkease.booking.exception.BookingStateException;
import com.parkease.booking.exception.UnauthorizedException;
import com.parkease.booking.repository.BookingRepository;
import com.parkease.booking.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final SpotClient spotClient;
    private final ParkingLotClient parkingLotClient;
    private final BookingEventProducer eventProducer;

    @Value("${booking.grace-period-minutes:30}")
    private int gracePeriodMinutes;

    @Override
    @Transactional
    public BookingResponse createBooking(Long userId, CreateBookingRequest request) {
        log.info("Creating booking for user {} spot {}", userId, request.getSpotId());

        // Check for double-booking: spot must not already be reserved/active
        bookingRepository.findActiveBySpotId(request.getSpotId()).ifPresent(existing -> {
            throw new BookingStateException("Spot " + request.getSpotId() + " is already booked (bookingId=" + existing.getBookingId() + ")");
        });

        // Reserve spot via Feign (pessimistic lock in spot-service prevents race condition)
        spotClient.reserveSpot(request.getSpotId());

        // Decrement available spots counter in parkinglot-service
        parkingLotClient.decrementSpots(request.getLotId());

        java.util.Map<String, Object> lot = parkingLotClient.getLotById(request.getLotId());
        BigDecimal pricePerHour = lot.get("pricePerHour") != null ? new BigDecimal(lot.get("pricePerHour").toString()) : BigDecimal.ZERO;

        Booking booking = Booking.builder()
                .userId(userId)
                .lotId(request.getLotId())
                .spotId(request.getSpotId())
                .vehiclePlate(request.getVehiclePlate())
                .vehicleType(request.getVehicleType())
                .bookingType(request.getBookingType())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .pricePerHour(pricePerHour)
                .status(BookingStatus.RESERVED)
                .build();

        Booking saved = bookingRepository.save(booking);

        // Publish event
        eventProducer.publishBookingCreated(BookingCreatedEvent.builder()
                .bookingId(saved.getBookingId())
                .userId(userId)
                .lotId(request.getLotId())
                .spotId(request.getSpotId())
                .vehiclePlate(request.getVehiclePlate())
                .bookingType(request.getBookingType().name())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .createdAt(saved.getCreatedAt())
                .build());

        return mapToResponse(saved);
    }

    @Override
    @Cacheable(value = "booking-details", key = "#bookingId")
    public BookingResponse getBookingById(Long bookingId) {
        return mapToResponse(findOrThrow(bookingId));
    }

    @Override
    public List<BookingResponse> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public List<BookingResponse> getBookingsByLot(Long lotId) {
        return bookingRepository.findByLotId(lotId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public List<BookingResponse> getActiveBookings(Long userId) {
        return bookingRepository.findActiveBookingsByUser(userId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CacheEvict(value = "booking-details", key = "#bookingId")
    public BookingResponse cancelBooking(Long bookingId, Long userId, String reason) {
        Booking booking = findOrThrow(bookingId);
        assertOwner(booking, userId);

        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingStateException("Cannot cancel a " + booking.getStatus() + " booking");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason(reason);
        booking.setUpdatedAt(LocalDateTime.now());
        bookingRepository.save(booking);

        // Release spot and increment lot counter
        spotClient.releaseSpot(booking.getSpotId());
        parkingLotClient.incrementSpots(booking.getLotId());

        // Publish event
        eventProducer.publishBookingCancelled(BookingCancelledEvent.builder()
                .bookingId(bookingId)
                .userId(userId)
                .lotId(booking.getLotId())
                .spotId(booking.getSpotId())
                .vehiclePlate(booking.getVehiclePlate())
                .reason(reason)
                .cancelledAt(LocalDateTime.now())
                .build());

        return mapToResponse(booking);
    }

    @Override
    @Transactional
    @CacheEvict(value = "booking-details", key = "#bookingId")
    public BookingResponse checkIn(Long bookingId, Long userId) {
        Booking booking = findOrThrow(bookingId);
        assertOwner(booking, userId);

        if (booking.getStatus() != BookingStatus.RESERVED) {
            throw new BookingStateException("Check-in allowed only for RESERVED bookings (current: " + booking.getStatus() + ")");
        }

        if (LocalDateTime.now().isBefore(booking.getStartTime())) {
            throw new BookingStateException("Cannot check-in before the reserved start time");
        }

        // Mark spot OCCUPIED
        spotClient.occupySpot(booking.getSpotId());

        booking.setStatus(BookingStatus.ACTIVE);
        booking.setCheckInTime(LocalDateTime.now());
        booking.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional
    @CacheEvict(value = "booking-details", key = "#bookingId")
    public BookingResponse checkOut(Long bookingId, Long userId) {
        Booking booking = findOrThrow(bookingId);
        assertOwner(booking, userId);

        if (booking.getStatus() != BookingStatus.ACTIVE) {
            throw new BookingStateException("Check-out allowed only for ACTIVE bookings (current: " + booking.getStatus() + ")");
        }

        LocalDateTime checkOut = LocalDateTime.now();
        booking.setCheckOutTime(checkOut);

        // Fare = max(1h, duration) * pricePerHour (minimum 1 hour as per PDF spec)
        BigDecimal fare = calculateFare(booking.getCheckInTime(), checkOut, booking.getPricePerHour());
        booking.setTotalAmount(fare);
        booking.setStatus(BookingStatus.COMPLETED);
        booking.setUpdatedAt(LocalDateTime.now());

        bookingRepository.save(booking);

        // Release spot and increment counter
        spotClient.releaseSpot(booking.getSpotId());
        parkingLotClient.incrementSpots(booking.getLotId());

        // Publish checkout event
        eventProducer.publishCheckoutCompleted(CheckoutCompletedEvent.builder()
                .bookingId(bookingId)
                .userId(userId)
                .lotId(booking.getLotId())
                .spotId(booking.getSpotId())
                .vehiclePlate(booking.getVehiclePlate())
                .checkInTime(booking.getCheckInTime())
                .checkOutTime(checkOut)
                .totalAmount(fare)
                .build());

        return mapToResponse(booking);
    }

    @Override
    @Transactional
    @CacheEvict(value = "booking-details", key = "#bookingId")
    public BookingResponse extendBooking(Long bookingId, Long userId, ExtendBookingRequest request) {
        Booking booking = findOrThrow(bookingId);
        assertOwner(booking, userId);

        if (booking.getStatus() != BookingStatus.RESERVED && booking.getStatus() != BookingStatus.ACTIVE) {
            throw new BookingStateException("Can only extend RESERVED or ACTIVE bookings");
        }
        if (request.getNewEndTime().isBefore(booking.getEndTime())) {
            throw new BookingStateException("New end time must be after current end time");
        }

        booking.setEndTime(request.getNewEndTime());
        booking.setUpdatedAt(LocalDateTime.now());
        return mapToResponse(bookingRepository.save(booking));
    }

    @Override
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll().stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    public long countByLotAndStatus(Long lotId, String status) {
        return bookingRepository.countByLotIdAndStatus(lotId, BookingStatus.valueOf(status));
    }

    /**
     * Scheduled job: auto-cancel expired pre-bookings every 5 minutes.
     * Expired = PRE_BOOKING that passed startTime + gracePeriod without check-in.
     */
    @Scheduled(fixedDelay = 300000) // every 5 minutes
    @Transactional
    public void autoCancelExpiredBookings() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(gracePeriodMinutes);
        List<Booking> expired = bookingRepository.findExpiredPreBookings(cutoff);

        if (!expired.isEmpty()) {
            log.info("Auto-cancelling {} expired pre-bookings", expired.size());
        }

        for (Booking booking : expired) {
            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancellationReason("Auto-cancelled: check-in grace period elapsed");
            booking.setUpdatedAt(LocalDateTime.now());
            bookingRepository.save(booking);

            try { spotClient.releaseSpot(booking.getSpotId()); } catch (Exception e) { log.warn("Could not release spot {}", booking.getSpotId()); }
            try { parkingLotClient.incrementSpots(booking.getLotId()); } catch (Exception e) { log.warn("Could not increment lot {}", booking.getLotId()); }

            eventProducer.publishBookingCancelled(BookingCancelledEvent.builder()
                    .bookingId(booking.getBookingId())
                    .userId(booking.getUserId())
                    .lotId(booking.getLotId())
                    .spotId(booking.getSpotId())
                    .reason("Auto-cancelled: grace period elapsed")
                    .cancelledAt(LocalDateTime.now())
                    .build());
        }
    }

    /**
     * Fare = max(1.0, durationInHours) * pricePerHour — minimum 1 hour charge per PDF spec.
     */
    private BigDecimal calculateFare(LocalDateTime checkIn, LocalDateTime checkOut, BigDecimal pricePerHour) {
        if (checkIn == null || pricePerHour == null) return BigDecimal.ZERO;
        long minutes = Duration.between(checkIn, checkOut).toMinutes();
        double hours = Math.max(1.0, minutes / 60.0);
        return pricePerHour.multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP);
    }

    private Booking findOrThrow(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));
    }

    private void assertOwner(Booking booking, Long userId) {
        if (!booking.getUserId().equals(userId)) {
            throw new UnauthorizedException("You are not authorized for booking " + booking.getBookingId());
        }
    }

    private BookingResponse mapToResponse(Booking b) {
        return BookingResponse.builder()
                .bookingId(b.getBookingId()).userId(b.getUserId()).lotId(b.getLotId())
                .spotId(b.getSpotId()).vehiclePlate(b.getVehiclePlate())
                .vehicleType(b.getVehicleType()).bookingType(b.getBookingType())
                .startTime(b.getStartTime()).endTime(b.getEndTime())
                .checkInTime(b.getCheckInTime()).checkOutTime(b.getCheckOutTime())
                .status(b.getStatus()).totalAmount(b.getTotalAmount())
                .pricePerHour(b.getPricePerHour()).cancellationReason(b.getCancellationReason())
                .paymentId(b.getPaymentId()).createdAt(b.getCreatedAt()).build();
    }
}
