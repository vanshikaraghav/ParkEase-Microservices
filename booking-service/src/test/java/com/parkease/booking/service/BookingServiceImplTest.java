package com.parkease.booking.service;

import com.parkease.booking.client.ParkingLotClient;
import com.parkease.booking.client.SpotClient;
import com.parkease.booking.dto.BookingResponse;
import com.parkease.booking.dto.CreateBookingRequest;
import com.parkease.booking.dto.ExtendBookingRequest;
import com.parkease.booking.entity.*;
import com.parkease.booking.events.*;
import com.parkease.booking.exception.BookingNotFoundException;
import com.parkease.booking.exception.BookingStateException;
import com.parkease.booking.exception.UnauthorizedException;
import com.parkease.booking.repository.BookingRepository;
import com.parkease.booking.service.impl.BookingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingServiceImpl Unit Tests")
class BookingServiceImplTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private SpotClient spotClient;
    @Mock private ParkingLotClient parkingLotClient;
    @Mock private BookingEventProducer eventProducer;

    @InjectMocks
    private BookingServiceImpl bookingService;

    // ── fixtures ─────────────────────────────────────────────────────────────
    private static final Long BOOKING_ID = 10L;
    private static final Long USER_ID    = 1L;
    private static final Long OTHER_USER = 99L;
    private static final Long LOT_ID     = 2L;
    private static final Long SPOT_ID    = 3L;
    private static final BigDecimal PRICE = new BigDecimal("50.00");

    private Booking reservedBooking;
    private Booking activeBooking;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();

        reservedBooking = Booking.builder()
                .bookingId(BOOKING_ID)
                .userId(USER_ID)
                .lotId(LOT_ID)
                .spotId(SPOT_ID)
                .vehiclePlate("KA01AB1234")
                .vehicleType(VehicleTypeRef.FOUR_WHEELER)
                .bookingType(BookingType.WALK_IN)
                .startTime(now)
                .endTime(now.plusHours(2))
                .status(BookingStatus.RESERVED)
                .pricePerHour(PRICE)
                .build();

        activeBooking = Booking.builder()
                .bookingId(BOOKING_ID)
                .userId(USER_ID)
                .lotId(LOT_ID)
                .spotId(SPOT_ID)
                .vehiclePlate("KA01AB1234")
                .vehicleType(VehicleTypeRef.FOUR_WHEELER)
                .bookingType(BookingType.WALK_IN)
                .startTime(now)
                .endTime(now.plusHours(2))
                .status(BookingStatus.ACTIVE)
                .checkInTime(now.minusMinutes(90))
                .pricePerHour(PRICE)
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // createBooking
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("createBooking()")
    class CreateBooking {

        private CreateBookingRequest buildRequest() {
            CreateBookingRequest req = new CreateBookingRequest();
            req.setLotId(LOT_ID);
            req.setSpotId(SPOT_ID);
            req.setVehiclePlate("KA01AB1234");
            req.setVehicleType(VehicleTypeRef.FOUR_WHEELER);
            req.setBookingType(BookingType.WALK_IN);
            req.setStartTime(LocalDateTime.now());
            req.setEndTime(LocalDateTime.now().plusHours(2));
            return req;
        }

        @Test
        @DisplayName("Should create booking and publish event when spot is free")
        void shouldCreateBookingSuccessfully() {
            when(bookingRepository.findActiveBySpotId(SPOT_ID)).thenReturn(Optional.empty());
            when(parkingLotClient.getLotById(LOT_ID))
                    .thenReturn(Map.of("pricePerHour", "50.00"));
            when(bookingRepository.save(any(Booking.class))).thenReturn(reservedBooking);

            BookingResponse response = bookingService.createBooking(USER_ID, buildRequest());

            assertThat(response.getStatus()).isEqualTo(BookingStatus.RESERVED);
            assertThat(response.getUserId()).isEqualTo(USER_ID);
            verify(spotClient).reserveSpot(SPOT_ID);
            verify(parkingLotClient).decrementSpots(LOT_ID);
            verify(eventProducer).publishBookingCreated(any(BookingCreatedEvent.class));
        }

        @Test
        @DisplayName("Should throw BookingStateException when spot is already booked")
        void shouldThrowWhenSpotAlreadyBooked() {
            when(bookingRepository.findActiveBySpotId(SPOT_ID))
                    .thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.createBooking(USER_ID, buildRequest()))
                    .isInstanceOf(BookingStateException.class)
                    .hasMessageContaining("already booked");
        }

        @Test
        @DisplayName("Should default pricePerHour to ZERO when lot has no price")
        void shouldDefaultPriceToZeroWhenMissing() {
            when(bookingRepository.findActiveBySpotId(SPOT_ID)).thenReturn(Optional.empty());
            when(parkingLotClient.getLotById(LOT_ID)).thenReturn(Map.of());
            Booking zeroPriceBooking = Booking.builder()
                    .bookingId(BOOKING_ID).userId(USER_ID).lotId(LOT_ID).spotId(SPOT_ID)
                    .vehiclePlate("KA01AB1234").vehicleType(VehicleTypeRef.FOUR_WHEELER)
                    .bookingType(BookingType.WALK_IN).status(BookingStatus.RESERVED)
                    .startTime(LocalDateTime.now()).endTime(LocalDateTime.now().plusHours(1))
                    .pricePerHour(BigDecimal.ZERO).build();
            when(bookingRepository.save(any(Booking.class))).thenReturn(zeroPriceBooking);

            BookingResponse response = bookingService.createBooking(USER_ID, buildRequest());

            assertThat(response.getPricePerHour()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getBookingById
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getBookingById()")
    class GetBookingById {

        @Test
        @DisplayName("Should return BookingResponse for existing booking")
        void shouldReturnBooking() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            BookingResponse response = bookingService.getBookingById(BOOKING_ID);

            assertThat(response.getBookingId()).isEqualTo(BOOKING_ID);
        }

        @Test
        @DisplayName("Should throw BookingNotFoundException for unknown ID")
        void shouldThrowWhenNotFound() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bookingService.getBookingById(BOOKING_ID))
                    .isInstanceOf(BookingNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getBookingsByUser
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getBookingsByUser()")
    class GetBookingsByUser {

        @Test
        @DisplayName("Should return list of bookings for user")
        void shouldReturnBookings() {
            when(bookingRepository.findByUserIdOrderByCreatedAtDesc(USER_ID))
                    .thenReturn(List.of(reservedBooking, activeBooking));

            List<BookingResponse> result = bookingService.getBookingsByUser(USER_ID);

            assertThat(result).hasSize(2);
        }

        @Test
        @DisplayName("Should return empty list when user has no bookings")
        void shouldReturnEmptyList() {
            when(bookingRepository.findByUserIdOrderByCreatedAtDesc(USER_ID))
                    .thenReturn(List.of());

            assertThat(bookingService.getBookingsByUser(USER_ID)).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getActiveBookings
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getActiveBookings()")
    class GetActiveBookings {

        @Test
        @DisplayName("Should return RESERVED and ACTIVE bookings for user")
        void shouldReturnActiveBookings() {
            when(bookingRepository.findActiveBookingsByUser(USER_ID))
                    .thenReturn(List.of(reservedBooking, activeBooking));

            List<BookingResponse> result = bookingService.getActiveBookings(USER_ID);

            assertThat(result).hasSize(2);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // cancelBooking
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("cancelBooking()")
    class CancelBooking {

        @Test
        @DisplayName("Should cancel RESERVED booking and release resources")
        void shouldCancelReservedBooking() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.cancelBooking(BOOKING_ID, USER_ID, "Changed my mind");

            assertThat(response.getStatus()).isEqualTo(BookingStatus.CANCELLED);
            verify(spotClient).releaseSpot(SPOT_ID);
            verify(parkingLotClient).incrementSpots(LOT_ID);
            verify(eventProducer).publishBookingCancelled(any(BookingCancelledEvent.class));
        }

        @Test
        @DisplayName("Should throw BookingStateException when cancelling COMPLETED booking")
        void shouldThrowWhenAlreadyCompleted() {
            reservedBooking.setStatus(BookingStatus.COMPLETED);
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.cancelBooking(BOOKING_ID, USER_ID, "reason"))
                    .isInstanceOf(BookingStateException.class)
                    .hasMessageContaining("COMPLETED");
        }

        @Test
        @DisplayName("Should throw BookingStateException when cancelling CANCELLED booking")
        void shouldThrowWhenAlreadyCancelled() {
            reservedBooking.setStatus(BookingStatus.CANCELLED);
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.cancelBooking(BOOKING_ID, USER_ID, "reason"))
                    .isInstanceOf(BookingStateException.class);
        }

        @Test
        @DisplayName("Should throw UnauthorizedException for wrong user")
        void shouldThrowForWrongUser() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.cancelBooking(BOOKING_ID, OTHER_USER, "reason"))
                    .isInstanceOf(UnauthorizedException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // checkIn
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("checkIn()")
    class CheckIn {

        @Test
        @DisplayName("Should set status to ACTIVE and mark spot OCCUPIED")
        void shouldCheckInSuccessfully() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.checkIn(BOOKING_ID, USER_ID);

            assertThat(response.getStatus()).isEqualTo(BookingStatus.ACTIVE);
            assertThat(response.getCheckInTime()).isNotNull();
            verify(spotClient).occupySpot(SPOT_ID);
        }

        @Test
        @DisplayName("Should throw BookingStateException when booking is not RESERVED")
        void shouldThrowWhenNotReserved() {
            reservedBooking.setStatus(BookingStatus.ACTIVE);
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.checkIn(BOOKING_ID, USER_ID))
                    .isInstanceOf(BookingStateException.class)
                    .hasMessageContaining("RESERVED");
        }

        @Test
        @DisplayName("Should throw UnauthorizedException for wrong user")
        void shouldThrowForWrongUser() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.checkIn(BOOKING_ID, OTHER_USER))
                    .isInstanceOf(UnauthorizedException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // checkOut
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("checkOut()")
    class CheckOut {

        @Test
        @DisplayName("Should set status to COMPLETED and calculate fare (min 1 hour)")
        void shouldCheckOutSuccessfully() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(activeBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.checkOut(BOOKING_ID, USER_ID);

            assertThat(response.getStatus()).isEqualTo(BookingStatus.COMPLETED);
            assertThat(response.getTotalAmount()).isNotNull();
            // 90 minutes @ 50/hr → max(1, 1.5)*50 = 75.00
            assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("75.00"));
            verify(spotClient).releaseSpot(SPOT_ID);
            verify(parkingLotClient).incrementSpots(LOT_ID);
            verify(eventProducer).publishCheckoutCompleted(any(CheckoutCompletedEvent.class));
        }

        @Test
        @DisplayName("Should charge minimum 1 hour for very short stays")
        void shouldChargeMinimumOneHour() {
            activeBooking.setCheckInTime(LocalDateTime.now().minusMinutes(10)); // only 10 min
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(activeBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.checkOut(BOOKING_ID, USER_ID);

            // min 1 hour → 1 * 50 = 50.00
            assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("50.00"));
        }

        @Test
        @DisplayName("Should throw BookingStateException when booking is not ACTIVE")
        void shouldThrowWhenNotActive() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.checkOut(BOOKING_ID, USER_ID))
                    .isInstanceOf(BookingStateException.class)
                    .hasMessageContaining("ACTIVE");
        }

        @Test
        @DisplayName("Should throw UnauthorizedException for wrong user")
        void shouldThrowForWrongUser() {
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(activeBooking));

            assertThatThrownBy(() -> bookingService.checkOut(BOOKING_ID, OTHER_USER))
                    .isInstanceOf(UnauthorizedException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // extendBooking
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("extendBooking()")
    class ExtendBooking {

        @Test
        @DisplayName("Should extend RESERVED booking end time")
        void shouldExtendReservedBooking() {
            LocalDateTime newEnd = reservedBooking.getEndTime().plusHours(1);
            ExtendBookingRequest req = new ExtendBookingRequest();
            req.setNewEndTime(newEnd);

            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.extendBooking(BOOKING_ID, USER_ID, req);

            assertThat(response.getEndTime()).isEqualTo(newEnd);
        }

        @Test
        @DisplayName("Should extend ACTIVE booking end time")
        void shouldExtendActiveBooking() {
            LocalDateTime newEnd = activeBooking.getEndTime().plusHours(2);
            ExtendBookingRequest req = new ExtendBookingRequest();
            req.setNewEndTime(newEnd);

            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(activeBooking));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            BookingResponse response = bookingService.extendBooking(BOOKING_ID, USER_ID, req);

            assertThat(response.getEndTime()).isEqualTo(newEnd);
        }

        @Test
        @DisplayName("Should throw BookingStateException when new end time is before current")
        void shouldThrowWhenNewEndTimeIsEarlier() {
            ExtendBookingRequest req = new ExtendBookingRequest();
            req.setNewEndTime(reservedBooking.getEndTime().minusHours(1));

            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.extendBooking(BOOKING_ID, USER_ID, req))
                    .isInstanceOf(BookingStateException.class)
                    .hasMessageContaining("after current end time");
        }

        @Test
        @DisplayName("Should throw BookingStateException for COMPLETED booking")
        void shouldThrowForCompletedBooking() {
            reservedBooking.setStatus(BookingStatus.COMPLETED);
            ExtendBookingRequest req = new ExtendBookingRequest();
            req.setNewEndTime(reservedBooking.getEndTime().plusHours(1));

            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.extendBooking(BOOKING_ID, USER_ID, req))
                    .isInstanceOf(BookingStateException.class);
        }

        @Test
        @DisplayName("Should throw UnauthorizedException for wrong user")
        void shouldThrowForWrongUser() {
            ExtendBookingRequest req = new ExtendBookingRequest();
            req.setNewEndTime(reservedBooking.getEndTime().plusHours(1));
            when(bookingRepository.findById(BOOKING_ID)).thenReturn(Optional.of(reservedBooking));

            assertThatThrownBy(() -> bookingService.extendBooking(BOOKING_ID, OTHER_USER, req))
                    .isInstanceOf(UnauthorizedException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getBookingsByLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getBookingsByLot()")
    class GetBookingsByLot {

        @Test
        @DisplayName("Should return bookings for a given lot")
        void shouldReturnBookingsForLot() {
            when(bookingRepository.findByLotId(LOT_ID)).thenReturn(List.of(reservedBooking));

            List<BookingResponse> result = bookingService.getBookingsByLot(LOT_ID);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getLotId()).isEqualTo(LOT_ID);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getAllBookings
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getAllBookings()")
    class GetAllBookings {

        @Test
        @DisplayName("Should return all bookings in system")
        void shouldReturnAllBookings() {
            when(bookingRepository.findAll()).thenReturn(List.of(reservedBooking, activeBooking));

            List<BookingResponse> result = bookingService.getAllBookings();

            assertThat(result).hasSize(2);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // countByLotAndStatus
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("countByLotAndStatus()")
    class CountByLotAndStatus {

        @Test
        @DisplayName("Should return count of bookings for lot and status")
        void shouldReturnCount() {
            when(bookingRepository.countByLotIdAndStatus(LOT_ID, BookingStatus.RESERVED)).thenReturn(5L);

            long count = bookingService.countByLotAndStatus(LOT_ID, "RESERVED");

            assertThat(count).isEqualTo(5L);
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException for invalid status string")
        void shouldThrowForInvalidStatus() {
            assertThatThrownBy(() -> bookingService.countByLotAndStatus(LOT_ID, "INVALID"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // autoCancelExpiredBookings
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("autoCancelExpiredBookings()")
    class AutoCancelExpiredBookings {

        @Test
        @DisplayName("Should cancel expired pre-bookings and publish events")
        void shouldAutoCancelExpiredBookings() {
            Booking expired = Booking.builder()
                    .bookingId(20L).userId(USER_ID).lotId(LOT_ID).spotId(SPOT_ID)
                    .vehiclePlate("MH12AB9999").vehicleType(VehicleTypeRef.TWO_WHEELER)
                    .bookingType(BookingType.PRE_BOOKING)
                    .startTime(LocalDateTime.now().minusHours(2))
                    .endTime(LocalDateTime.now().minusHours(1))
                    .status(BookingStatus.RESERVED).pricePerHour(PRICE).build();

            when(bookingRepository.findExpiredPreBookings(any(LocalDateTime.class)))
                    .thenReturn(List.of(expired));
            when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

            bookingService.autoCancelExpiredBookings();

            assertThat(expired.getStatus()).isEqualTo(BookingStatus.CANCELLED);
            verify(spotClient).releaseSpot(SPOT_ID);
            verify(parkingLotClient).incrementSpots(LOT_ID);
            verify(eventProducer).publishBookingCancelled(any(BookingCancelledEvent.class));
        }

        @Test
        @DisplayName("Should do nothing when there are no expired bookings")
        void shouldDoNothingWhenNoneExpired() {
            when(bookingRepository.findExpiredPreBookings(any(LocalDateTime.class)))
                    .thenReturn(List.of());

            bookingService.autoCancelExpiredBookings();

            verify(bookingRepository, never()).save(any());
            verify(eventProducer, never()).publishBookingCancelled(any());
        }

        @Test
        @DisplayName("Should continue even if spot/lot client throws during auto-cancel")
        void shouldContinueWhenClientThrows() {
            Booking expired = Booking.builder()
                    .bookingId(21L).userId(USER_ID).lotId(LOT_ID).spotId(SPOT_ID)
                    .vehiclePlate("DL1C2222").vehicleType(VehicleTypeRef.FOUR_WHEELER)
                    .bookingType(BookingType.PRE_BOOKING)
                    .startTime(LocalDateTime.now().minusHours(3))
                    .endTime(LocalDateTime.now().minusHours(2))
                    .status(BookingStatus.RESERVED).pricePerHour(PRICE).build();

            when(bookingRepository.findExpiredPreBookings(any())).thenReturn(List.of(expired));
            when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            doThrow(new RuntimeException("Feign error")).when(spotClient).releaseSpot(SPOT_ID);

            assertThatCode(() -> bookingService.autoCancelExpiredBookings())
                    .doesNotThrowAnyException();

            verify(eventProducer).publishBookingCancelled(any());
        }
    }
}
