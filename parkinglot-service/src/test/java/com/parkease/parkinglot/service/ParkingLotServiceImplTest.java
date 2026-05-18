package com.parkease.parkinglot.service;

import com.parkease.parkinglot.dto.CreateLotRequest;
import com.parkease.parkinglot.dto.ParkingLotResponse;
import com.parkease.parkinglot.entity.ApprovalStatus;
import com.parkease.parkinglot.entity.ParkingLot;
import com.parkease.parkinglot.exception.LotNotFoundException;
import com.parkease.parkinglot.exception.UnauthorizedException;
import com.parkease.parkinglot.repository.ParkingLotRepository;
import com.parkease.parkinglot.service.impl.ParkingLotServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ParkingLotServiceImpl Unit Tests")
class ParkingLotServiceImplTest {

    @Mock private ParkingLotRepository lotRepository;

    @InjectMocks
    private ParkingLotServiceImpl parkingLotService;

    // ── fixtures ─────────────────────────────────────────────────────────────
    private static final Long LOT_ID     = 1L;
    private static final Long MANAGER_ID = 10L;
    private static final Long OTHER_MGR  = 99L;

    private ParkingLot approvedLot;
    private ParkingLot pendingLot;

    @BeforeEach
    void setUp() {
        approvedLot = ParkingLot.builder()
                .lotId(LOT_ID)
                .name("City Centre Parking")
                .address("MG Road")
                .city("Bangalore")
                .latitude(12.9716)
                .longitude(77.5946)
                .totalSpots(100)
                .availableSpots(80)
                .managerId(MANAGER_ID)
                .isOpen(true)
                .approvalStatus(ApprovalStatus.APPROVED)
                .pricePerHour(50.0)
                .openTime(LocalTime.of(6, 0))
                .closeTime(LocalTime.of(23, 0))
                .build();

        pendingLot = ParkingLot.builder()
                .lotId(2L)
                .name("New Lot")
                .address("White Field")
                .city("Bangalore")
                .latitude(12.9780)
                .longitude(77.7500)
                .totalSpots(50)
                .availableSpots(50)
                .managerId(MANAGER_ID)
                .isOpen(false)
                .approvalStatus(ApprovalStatus.PENDING)
                .pricePerHour(40.0)
                .build();
    }

    private CreateLotRequest buildRequest() {
        CreateLotRequest req = new CreateLotRequest();
        req.setName("Test Lot");
        req.setAddress("Some Street");
        req.setCity("Hyderabad");
        req.setLatitude(17.385);
        req.setLongitude(78.4867);
        req.setTotalSpots(30);
        req.setPricePerHour(35.0);
        req.setOpenTime(LocalTime.of(8, 0));
        req.setCloseTime(LocalTime.of(22, 0));
        return req;
    }

    // ════════════════════════════════════════════════════════════════════════
    // createLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("createLot()")
    class CreateLot {

        @Test
        @DisplayName("Should create lot with PENDING status and save to repository")
        void shouldCreateLotSuccessfully() {
            when(lotRepository.save(any(ParkingLot.class))).thenReturn(pendingLot);

            ParkingLotResponse response = parkingLotService.createLot(MANAGER_ID, buildRequest());

            assertThat(response).isNotNull();
            assertThat(response.getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
            verify(lotRepository).save(argThat(lot ->
                    lot.getManagerId().equals(MANAGER_ID) &&
                    lot.getApprovalStatus() == ApprovalStatus.PENDING &&
                    !lot.getIsOpen()
            ));
        }

        @Test
        @DisplayName("Should set availableSpots equal to totalSpots on creation")
        void shouldSetAvailableSpotsToTotal() {
            CreateLotRequest req = buildRequest();
            req.setTotalSpots(30);

            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> {
                ParkingLot l = inv.getArgument(0);
                l.setLotId(5L);
                return l;
            });

            parkingLotService.createLot(MANAGER_ID, req);

            verify(lotRepository).save(argThat(lot ->
                    lot.getTotalSpots().equals(30) && lot.getAvailableSpots().equals(30)
            ));
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getLotById
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getLotById()")
    class GetLotById {

        @Test
        @DisplayName("Should return ParkingLotResponse for existing lot")
        void shouldReturnLot() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));

            ParkingLotResponse response = parkingLotService.getLotById(LOT_ID);

            assertThat(response.getLotId()).isEqualTo(LOT_ID);
            assertThat(response.getName()).isEqualTo("City Centre Parking");
        }

        @Test
        @DisplayName("Should throw LotNotFoundException for unknown ID")
        void shouldThrowWhenNotFound() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> parkingLotService.getLotById(LOT_ID))
                    .isInstanceOf(LotNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getLotsByCity
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getLotsByCity()")
    class GetLotsByCity {

        @Test
        @DisplayName("Should return only APPROVED lots for city")
        void shouldReturnApprovedLots() {
            when(lotRepository.findByCityIgnoreCaseAndApprovalStatus("Bangalore", ApprovalStatus.APPROVED))
                    .thenReturn(List.of(approvedLot));

            List<ParkingLotResponse> result = parkingLotService.getLotsByCity("Bangalore");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        }

        @Test
        @DisplayName("Should return empty list when no approved lots in city")
        void shouldReturnEmptyForUnknownCity() {
            when(lotRepository.findByCityIgnoreCaseAndApprovalStatus("Chennai", ApprovalStatus.APPROVED))
                    .thenReturn(List.of());

            assertThat(parkingLotService.getLotsByCity("Chennai")).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getNearbyLots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getNearbyLots()")
    class GetNearbyLots {

        @Test
        @DisplayName("Should return lots with computed distance")
        void shouldReturnNearbyLotsWithDistance() {
            when(lotRepository.findNearby(12.9716, 77.5946, 5.0))
                    .thenReturn(List.of(approvedLot));

            List<ParkingLotResponse> result = parkingLotService.getNearbyLots(12.9716, 77.5946, 5.0);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getDistanceKm()).isNotNull();
            assertThat(result.get(0).getDistanceKm()).isGreaterThanOrEqualTo(0.0);
        }

        @Test
        @DisplayName("Should return empty list when no lots within radius")
        void shouldReturnEmptyWhenNoneNearby() {
            when(lotRepository.findNearby(anyDouble(), anyDouble(), anyDouble()))
                    .thenReturn(List.of());

            assertThat(parkingLotService.getNearbyLots(0.0, 0.0, 1.0)).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getLotsByManager
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getLotsByManager()")
    class GetLotsByManager {

        @Test
        @DisplayName("Should return lots owned by manager")
        void shouldReturnManagerLots() {
            when(lotRepository.findByManagerId(MANAGER_ID)).thenReturn(List.of(approvedLot, pendingLot));

            List<ParkingLotResponse> result = parkingLotService.getLotsByManager(MANAGER_ID);

            assertThat(result).hasSize(2);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // updateLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("updateLot()")
    class UpdateLot {

        @Test
        @DisplayName("Should update lot fields and return response")
        void shouldUpdateLotSuccessfully() {
            CreateLotRequest req = buildRequest();
            req.setName("Updated Lot");

            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));
            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> inv.getArgument(0));

            ParkingLotResponse response = parkingLotService.updateLot(LOT_ID, MANAGER_ID, req);

            assertThat(response.getName()).isEqualTo("Updated Lot");
        }

        @Test
        @DisplayName("Should throw UnauthorizedException when manager is not the owner")
        void shouldThrowForWrongManager() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));

            assertThatThrownBy(() -> parkingLotService.updateLot(LOT_ID, OTHER_MGR, buildRequest()))
                    .isInstanceOf(UnauthorizedException.class);
        }

        @Test
        @DisplayName("Should throw LotNotFoundException for unknown lot")
        void shouldThrowWhenNotFound() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> parkingLotService.updateLot(LOT_ID, MANAGER_ID, buildRequest()))
                    .isInstanceOf(LotNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // toggleOpen
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("toggleOpen()")
    class ToggleOpen {

        @Test
        @DisplayName("Should toggle isOpen from true to false")
        void shouldToggleOpenToFalse() {
            approvedLot.setIsOpen(true);
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));
            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> inv.getArgument(0));

            ParkingLotResponse response = parkingLotService.toggleOpen(LOT_ID, MANAGER_ID);

            assertThat(response.getIsOpen()).isFalse();
        }

        @Test
        @DisplayName("Should toggle isOpen from false to true")
        void shouldToggleOpenToTrue() {
            approvedLot.setIsOpen(false);
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));
            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> inv.getArgument(0));

            ParkingLotResponse response = parkingLotService.toggleOpen(LOT_ID, MANAGER_ID);

            assertThat(response.getIsOpen()).isTrue();
        }

        @Test
        @DisplayName("Should throw IllegalStateException when lot is not approved")
        void shouldThrowWhenNotApproved() {
            pendingLot.setManagerId(MANAGER_ID);
            when(lotRepository.findById(2L)).thenReturn(Optional.of(pendingLot));

            assertThatThrownBy(() -> parkingLotService.toggleOpen(2L, MANAGER_ID))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("approved");
        }

        @Test
        @DisplayName("Should throw UnauthorizedException for wrong manager")
        void shouldThrowForWrongManager() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));

            assertThatThrownBy(() -> parkingLotService.toggleOpen(LOT_ID, OTHER_MGR))
                    .isInstanceOf(UnauthorizedException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // deleteLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("deleteLot()")
    class DeleteLot {

        @Test
        @DisplayName("Should delete lot when manager is owner")
        void shouldDeleteLotSuccessfully() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));

            assertThatCode(() -> parkingLotService.deleteLot(LOT_ID, MANAGER_ID))
                    .doesNotThrowAnyException();

            verify(lotRepository).delete(approvedLot);
        }

        @Test
        @DisplayName("Should throw UnauthorizedException when not the owner")
        void shouldThrowForWrongManager() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.of(approvedLot));

            assertThatThrownBy(() -> parkingLotService.deleteLot(LOT_ID, OTHER_MGR))
                    .isInstanceOf(UnauthorizedException.class);
        }

        @Test
        @DisplayName("Should throw LotNotFoundException for unknown lot")
        void shouldThrowWhenNotFound() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> parkingLotService.deleteLot(LOT_ID, MANAGER_ID))
                    .isInstanceOf(LotNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // approveLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("approveLot()")
    class ApproveLot {

        @Test
        @DisplayName("Should set APPROVED status and isOpen=true")
        void shouldApproveLot() {
            when(lotRepository.findById(2L)).thenReturn(Optional.of(pendingLot));
            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> inv.getArgument(0));

            ParkingLotResponse response = parkingLotService.approveLot(2L);

            assertThat(response.getApprovalStatus()).isEqualTo(ApprovalStatus.APPROVED);
            assertThat(response.getIsOpen()).isTrue();
        }

        @Test
        @DisplayName("Should throw LotNotFoundException for unknown lot")
        void shouldThrowWhenNotFound() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> parkingLotService.approveLot(LOT_ID))
                    .isInstanceOf(LotNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // rejectLot
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("rejectLot()")
    class RejectLot {

        @Test
        @DisplayName("Should set REJECTED status and store reason")
        void shouldRejectLot() {
            when(lotRepository.findById(2L)).thenReturn(Optional.of(pendingLot));
            when(lotRepository.save(any(ParkingLot.class))).thenAnswer(inv -> inv.getArgument(0));

            ParkingLotResponse response = parkingLotService.rejectLot(2L, "Insufficient space");

            assertThat(response.getApprovalStatus()).isEqualTo(ApprovalStatus.REJECTED);
        }

        @Test
        @DisplayName("Should throw LotNotFoundException for unknown lot")
        void shouldThrowWhenNotFound() {
            when(lotRepository.findById(LOT_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> parkingLotService.rejectLot(LOT_ID, "reason"))
                    .isInstanceOf(LotNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getPendingLots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getPendingLots()")
    class GetPendingLots {

        @Test
        @DisplayName("Should return all PENDING lots")
        void shouldReturnPendingLots() {
            when(lotRepository.findByApprovalStatus(ApprovalStatus.PENDING))
                    .thenReturn(List.of(pendingLot));

            List<ParkingLotResponse> result = parkingLotService.getPendingLots();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getApprovalStatus()).isEqualTo(ApprovalStatus.PENDING);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // searchLots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("searchLots()")
    class SearchLots {

        @Test
        @DisplayName("Should return matching lots for keyword")
        void shouldReturnMatchingLots() {
            when(lotRepository.searchAvailableLots("Bangalore")).thenReturn(List.of(approvedLot));

            List<ParkingLotResponse> result = parkingLotService.searchLots("Bangalore");

            assertThat(result).hasSize(1);
        }

        @Test
        @DisplayName("Should return empty list when no matches found")
        void shouldReturnEmptyForNoMatches() {
            when(lotRepository.searchAvailableLots("xyz")).thenReturn(List.of());

            assertThat(parkingLotService.searchLots("xyz")).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // decrementAvailableSpots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("decrementAvailableSpots()")
    class DecrementAvailableSpots {

        @Test
        @DisplayName("Should call repository decrement query")
        void shouldDecrement() {
            when(lotRepository.decrementAvailableSpots(LOT_ID)).thenReturn(1);

            assertThatCode(() -> parkingLotService.decrementAvailableSpots(LOT_ID))
                    .doesNotThrowAnyException();

            verify(lotRepository).decrementAvailableSpots(LOT_ID);
        }

        @Test
        @DisplayName("Should throw IllegalStateException when no spots to decrement (returns 0 rows)")
        void shouldThrowWhenNoSpotsAvailable() {
            when(lotRepository.decrementAvailableSpots(LOT_ID)).thenReturn(0);

            assertThatThrownBy(() -> parkingLotService.decrementAvailableSpots(LOT_ID))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("No available spots");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // incrementAvailableSpots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("incrementAvailableSpots()")
    class IncrementAvailableSpots {

        @Test
        @DisplayName("Should call repository increment query")
        void shouldIncrement() {
            when(lotRepository.incrementAvailableSpots(LOT_ID)).thenReturn(1);

            assertThatCode(() -> parkingLotService.incrementAvailableSpots(LOT_ID))
                    .doesNotThrowAnyException();

            verify(lotRepository).incrementAvailableSpots(LOT_ID);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getAllLots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getAllLots()")
    class GetAllLots {

        @Test
        @DisplayName("Should return all lots regardless of status")
        void shouldReturnAllLots() {
            when(lotRepository.findAll()).thenReturn(List.of(approvedLot, pendingLot));

            List<ParkingLotResponse> result = parkingLotService.getAllLots();

            assertThat(result).hasSize(2);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // updateAvailableSpots
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("updateAvailableSpots()")
    class UpdateAvailableSpots {

        @Test
        @DisplayName("Should call decrement when delta is negative")
        void shouldDecrementForNegativeDelta() {
            when(lotRepository.decrementAvailableSpots(LOT_ID)).thenReturn(1);

            parkingLotService.updateAvailableSpots(LOT_ID, -1);

            verify(lotRepository).decrementAvailableSpots(LOT_ID);
            verify(lotRepository, never()).incrementAvailableSpots(anyLong());
        }

        @Test
        @DisplayName("Should call increment when delta is positive")
        void shouldIncrementForPositiveDelta() {
            when(lotRepository.incrementAvailableSpots(LOT_ID)).thenReturn(1);

            parkingLotService.updateAvailableSpots(LOT_ID, 1);

            verify(lotRepository).incrementAvailableSpots(LOT_ID);
            verify(lotRepository, never()).decrementAvailableSpots(anyLong());
        }

        @Test
        @DisplayName("Should do nothing when delta is zero")
        void shouldDoNothingForZeroDelta() {
            parkingLotService.updateAvailableSpots(LOT_ID, 0);

            verify(lotRepository, never()).decrementAvailableSpots(anyLong());
            verify(lotRepository, never()).incrementAvailableSpots(anyLong());
        }
    }
}
