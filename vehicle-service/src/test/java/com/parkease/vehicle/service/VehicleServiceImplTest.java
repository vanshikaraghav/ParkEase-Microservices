package com.parkease.vehicle.service;

import com.parkease.vehicle.dto.VehicleRequest;
import com.parkease.vehicle.dto.VehicleResponse;
import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.exception.VehicleAlreadyExistsException;
import com.parkease.vehicle.exception.VehicleNotFoundException;
import com.parkease.vehicle.repository.VehicleRepository;
import com.parkease.vehicle.service.impl.VehicleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VehicleServiceImpl Unit Tests")
class VehicleServiceImplTest {

    @Mock private VehicleRepository vehicleRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    private static final Long OWNER_ID = 1L;
    private static final Long VEHICLE_ID = 10L;
    private static final String PLATE = "KA01AB1234";

    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        vehicle = Vehicle.builder()
                .vehicleId(VEHICLE_ID)
                .ownerId(OWNER_ID)
                .plateNumber(PLATE)
                .make("Honda")
                .model("Civic")
                .isDefault(true)
                .isActive(true)
                .build();
    }

    @Nested
    @DisplayName("addVehicle()")
    class AddVehicle {
        @Test
        @DisplayName("Should add new vehicle successfully")
        void shouldAddVehicle() {
            VehicleRequest req = new VehicleRequest();
            req.setPlateNumber(PLATE);
            req.setIsDefault(true);

            when(vehicleRepository.existsByPlateNumber(PLATE)).thenReturn(false);
            when(vehicleRepository.findByOwnerIdAndIsDefaultTrue(OWNER_ID)).thenReturn(Optional.empty());
            when(vehicleRepository.save(any(Vehicle.class))).thenReturn(vehicle);

            VehicleResponse response = vehicleService.addVehicle(OWNER_ID, req);

            assertThat(response.getPlateNumber()).isEqualTo(PLATE);
        }

        @Test
        @DisplayName("Should throw if plate already registered")
        void shouldThrowIfPlateExists() {
            VehicleRequest req = new VehicleRequest();
            req.setPlateNumber(PLATE);

            when(vehicleRepository.existsByPlateNumber(PLATE)).thenReturn(true);

            assertThatThrownBy(() -> vehicleService.addVehicle(OWNER_ID, req))
                    .isInstanceOf(VehicleAlreadyExistsException.class);
        }
    }

    @Nested
    @DisplayName("updateVehicle()")
    class UpdateVehicle {
        @Test
        @DisplayName("Should update vehicle successfully")
        void shouldUpdateVehicle() {
            VehicleRequest req = new VehicleRequest();
            req.setMake("Toyota");

            when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
            when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

            VehicleResponse response = vehicleService.updateVehicle(VEHICLE_ID, OWNER_ID, req);

            assertThat(response.getMake()).isEqualTo("Toyota");
        }

        @Test
        @DisplayName("Should throw SecurityException if owner doesn't match")
        void shouldThrowSecurityException() {
            when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));

            assertThatThrownBy(() -> vehicleService.updateVehicle(VEHICLE_ID, 99L, new VehicleRequest()))
                    .isInstanceOf(SecurityException.class);
        }
    }

    @Nested
    @DisplayName("Queries and other operations")
    class QueriesAndOperations {
        @Test
        @DisplayName("Should get my vehicles")
        void shouldGetMyVehicles() {
            when(vehicleRepository.findByOwnerId(OWNER_ID)).thenReturn(List.of(vehicle));
            assertThat(vehicleService.getMyVehicles(OWNER_ID)).hasSize(1);
        }

        @Test
        @DisplayName("Should get vehicle by id")
        void shouldGetById() {
            when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
            assertThat(vehicleService.getVehicleById(VEHICLE_ID).getVehicleId()).isEqualTo(VEHICLE_ID);
        }

        @Test
        @DisplayName("Should get vehicle by plate")
        void shouldGetByPlate() {
            when(vehicleRepository.findByPlateNumber(PLATE)).thenReturn(Optional.of(vehicle));
            assertThat(vehicleService.getByPlate(PLATE).getPlateNumber()).isEqualTo(PLATE);
        }

        @Test
        @DisplayName("Should delete vehicle (soft delete)")
        void shouldDeleteVehicle() {
            when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
            vehicleService.deleteVehicle(VEHICLE_ID, OWNER_ID);
            assertThat(vehicle.getIsActive()).isFalse();
            verify(vehicleRepository).save(vehicle);
        }

        @Test
        @DisplayName("Should set default vehicle")
        void shouldSetDefault() {
            when(vehicleRepository.findById(VEHICLE_ID)).thenReturn(Optional.of(vehicle));
            when(vehicleRepository.findByOwnerIdAndIsDefaultTrue(OWNER_ID)).thenReturn(Optional.empty());
            when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

            VehicleResponse response = vehicleService.setDefault(VEHICLE_ID, OWNER_ID);
            assertThat(response.getIsDefault()).isTrue();
        }
    }
}
