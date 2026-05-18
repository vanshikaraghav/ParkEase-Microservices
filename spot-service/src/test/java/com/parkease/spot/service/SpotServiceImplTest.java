package com.parkease.spot.service;

import com.parkease.spot.dto.AddSpotRequest;
import com.parkease.spot.dto.BulkAddSpotRequest;
import com.parkease.spot.dto.SpotResponse;
import com.parkease.spot.entity.ParkingSpot;
import com.parkease.spot.entity.SpotStatus;
import com.parkease.spot.entity.SpotType;
import com.parkease.spot.entity.VehicleType;
import com.parkease.spot.exception.SpotNotFoundException;
import com.parkease.spot.exception.SpotStatusException;
import com.parkease.spot.repository.SpotRepository;
import com.parkease.spot.service.impl.SpotServiceImpl;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpotServiceImpl Unit Tests")
class SpotServiceImplTest {

    @Mock private SpotRepository spotRepository;

    @InjectMocks
    private SpotServiceImpl spotService;

    private static final Long SPOT_ID = 100L;
    private static final Long LOT_ID = 10L;

    private ParkingSpot availableSpot;

    @BeforeEach
    void setUp() {
        availableSpot = ParkingSpot.builder()
                .spotId(SPOT_ID)
                .lotId(LOT_ID)
                .spotNumber("C-1-001")
                .floor(1)
                .spotType(SpotType.COMPACT)
                .vehicleType(VehicleType.TWO_WHEELER)
                .status(SpotStatus.AVAILABLE)
                .pricePerHour(20.00)
                .isHandicapped(false)
                .isEVCharging(false)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("addSpot()")
    class AddSpot {
        @Test
        @DisplayName("Should add new spot successfully")
        void shouldAddSpot() {
            AddSpotRequest req = new AddSpotRequest();
            req.setLotId(LOT_ID);
            req.setSpotNumber("C-1-001");
            req.setFloor(1);
            req.setSpotType(SpotType.COMPACT);
            req.setVehicleType(VehicleType.TWO_WHEELER);
            req.setPricePerHour(20.00);

            when(spotRepository.save(any(ParkingSpot.class))).thenReturn(availableSpot);

            SpotResponse response = spotService.addSpot(req);

            assertThat(response.getSpotId()).isEqualTo(SPOT_ID);
            assertThat(response.getStatus()).isEqualTo(SpotStatus.AVAILABLE);
        }
    }

    @Nested
    @DisplayName("addBulkSpots()")
    class AddBulkSpots {
        @Test
        @DisplayName("Should add multiple spots successfully")
        void shouldAddBulkSpots() {
            BulkAddSpotRequest req = new BulkAddSpotRequest();
            req.setLotId(LOT_ID);
            BulkAddSpotRequest.SpotDetail detail = new BulkAddSpotRequest.SpotDetail();
            detail.setCount(2);
            detail.setFloor(1);
            detail.setSpotType(SpotType.COMPACT);
            detail.setVehicleType(VehicleType.FOUR_WHEELER);
            req.setSpots(List.of(detail));

            when(spotRepository.countByLotId(LOT_ID)).thenReturn(0L);
            when(spotRepository.saveAll(anyList())).thenReturn(List.of(availableSpot, availableSpot));

            List<SpotResponse> responses = spotService.addBulkSpots(req);

            assertThat(responses).hasSize(2);
        }
    }

    @Nested
    @DisplayName("getSpotById()")
    class GetSpotById {
        @Test
        @DisplayName("Should return spot if found")
        void shouldReturnSpot() {
            when(spotRepository.findById(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            SpotResponse response = spotService.getSpotById(SPOT_ID);
            assertThat(response.getSpotId()).isEqualTo(SPOT_ID);
        }

        @Test
        @DisplayName("Should throw if not found")
        void shouldThrowIfNotFound() {
            when(spotRepository.findById(SPOT_ID)).thenReturn(Optional.empty());
            assertThatThrownBy(() -> spotService.getSpotById(SPOT_ID))
                    .isInstanceOf(SpotNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Status Transitions (reserve, occupy, release)")
    class StatusTransitions {
        @Test
        @DisplayName("Should reserve spot if AVAILABLE")
        void shouldReserveSpot() {
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            when(spotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            SpotResponse response = spotService.reserveSpot(SPOT_ID);
            assertThat(response.getStatus()).isEqualTo(SpotStatus.RESERVED);
        }

        @Test
        @DisplayName("Should throw if reserving non-AVAILABLE spot")
        void shouldThrowReservingNonAvailable() {
            availableSpot.setStatus(SpotStatus.RESERVED);
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot));

            assertThatThrownBy(() -> spotService.reserveSpot(SPOT_ID))
                    .isInstanceOf(SpotStatusException.class);
        }

        @Test
        @DisplayName("Should occupy spot if RESERVED")
        void shouldOccupySpot() {
            availableSpot.setStatus(SpotStatus.RESERVED);
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            when(spotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            SpotResponse response = spotService.occupySpot(SPOT_ID);
            assertThat(response.getStatus()).isEqualTo(SpotStatus.OCCUPIED);
        }

        @Test
        @DisplayName("Should throw if occupying non-RESERVED spot")
        void shouldThrowOccupyingNonReserved() {
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot)); // is AVAILABLE

            assertThatThrownBy(() -> spotService.occupySpot(SPOT_ID))
                    .isInstanceOf(SpotStatusException.class);
        }

        @Test
        @DisplayName("Should release spot if not AVAILABLE")
        void shouldReleaseSpot() {
            availableSpot.setStatus(SpotStatus.OCCUPIED);
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            when(spotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            SpotResponse response = spotService.releaseSpot(SPOT_ID);
            assertThat(response.getStatus()).isEqualTo(SpotStatus.AVAILABLE);
        }

        @Test
        @DisplayName("Should throw if releasing already AVAILABLE spot")
        void shouldThrowReleasingAvailable() {
            when(spotRepository.findByIdWithLock(SPOT_ID)).thenReturn(Optional.of(availableSpot));

            assertThatThrownBy(() -> spotService.releaseSpot(SPOT_ID))
                    .isInstanceOf(SpotStatusException.class);
        }
    }

    @Nested
    @DisplayName("Queries and Updates")
    class QueriesUpdates {
        @Test
        @DisplayName("Should get available spots")
        void shouldGetAvailableSpots() {
            when(spotRepository.findByLotIdAndStatus(LOT_ID, SpotStatus.AVAILABLE)).thenReturn(List.of(availableSpot));
            assertThat(spotService.getAvailableSpots(LOT_ID)).hasSize(1);
        }

        @Test
        @DisplayName("Should update spot successfully")
        void shouldUpdateSpot() {
            AddSpotRequest req = new AddSpotRequest();
            req.setSpotType(SpotType.LARGE);
            when(spotRepository.findById(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            when(spotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            SpotResponse response = spotService.updateSpot(SPOT_ID, req);
            assertThat(response.getSpotType()).isEqualTo(SpotType.LARGE);
        }

        @Test
        @DisplayName("Should delete spot")
        void shouldDeleteSpot() {
            when(spotRepository.findById(SPOT_ID)).thenReturn(Optional.of(availableSpot));
            spotService.deleteSpot(SPOT_ID);
            verify(spotRepository).deleteBySpotId(SPOT_ID);
        }
        
        @Test
        @DisplayName("Should get by type and lot")
        void shouldGetByTypeAndLot() {
            when(spotRepository.findByLotIdAndSpotType(LOT_ID, SpotType.COMPACT)).thenReturn(List.of(availableSpot));
            assertThat(spotService.getByTypeAndLot(LOT_ID, SpotType.COMPACT)).hasSize(1);
        }

        @Test
        @DisplayName("Should get by vehicle type and lot")
        void shouldGetByVehicleTypeAndLot() {
            when(spotRepository.findByLotIdAndVehicleType(LOT_ID, VehicleType.TWO_WHEELER)).thenReturn(List.of(availableSpot));
            assertThat(spotService.getByVehicleTypeAndLot(LOT_ID, VehicleType.TWO_WHEELER)).hasSize(1);
        }

        @Test
        @DisplayName("Should count available spots")
        void shouldCountAvailableSpots() {
            when(spotRepository.countByLotIdAndStatus(LOT_ID, SpotStatus.AVAILABLE)).thenReturn(5L);
            assertThat(spotService.countAvailableSpots(LOT_ID)).isEqualTo(5L);
        }

        @Test
        @DisplayName("Should get spots by lot")
        void shouldGetSpotsByLot() {
            when(spotRepository.findByLotId(LOT_ID)).thenReturn(List.of(availableSpot));
            assertThat(spotService.getSpotsByLot(LOT_ID)).hasSize(1);
        }
    }
}
