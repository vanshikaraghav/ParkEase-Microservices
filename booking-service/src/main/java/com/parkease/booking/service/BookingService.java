package com.parkease.booking.service;

import com.parkease.booking.dto.*;
import java.util.List;

public interface BookingService {
    BookingResponse createBooking(Long userId, CreateBookingRequest request);
    BookingResponse getBookingById(Long bookingId);
    List<BookingResponse> getBookingsByUser(Long userId);
    List<BookingResponse> getBookingsByLot(Long lotId);
    List<BookingResponse> getActiveBookings(Long userId);
    BookingResponse cancelBooking(Long bookingId, Long userId, String reason);
    BookingResponse checkIn(Long bookingId, Long userId);
    BookingResponse checkOut(Long bookingId, Long userId);
    BookingResponse extendBooking(Long bookingId, Long userId, ExtendBookingRequest request);
    List<BookingResponse> getAllBookings();
    long countByLotAndStatus(Long lotId, String status);
}
