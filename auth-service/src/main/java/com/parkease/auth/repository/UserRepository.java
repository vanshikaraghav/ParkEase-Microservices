package com.parkease.auth.repository;

import com.parkease.auth.entity.Role;
import com.parkease.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findAllByRole(Role role);

    Optional<User> findByVehiclePlate(String vehiclePlate);

    Optional<User> findByPhone(String phone);

//    Optional<User> findByProviderAndProviderId(String provider, String providerId);

    List<User> findByIsActive(Boolean isActive);

    void deleteByUserId(Long userId);
}
