package com.parkease.auth.repository;

import com.parkease.auth.entity.Role;
import com.parkease.auth.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        testUser = User.builder()
                .fullName("Harshita Agrawal")
                .email("harshita@gmail.com")
                .passwordHash("hashed")
                .phone("9876543210")
                .role(Role.DRIVER)
                .vehiclePlate("MH01AB1234")
                .isActive(true)
                .build();
        userRepository.save(testUser);
    }

    @Test
    void findByEmail_ShouldReturnUser() {
        Optional<User> found = userRepository.findByEmail("harshita@gmail.com");
        assertThat(found).isPresent();
        assertThat(found.get().getFullName()).isEqualTo("Harshita Agrawal");
    }

    @Test
    void existsByEmail_ShouldReturnTrue_WhenExists() {
        assertThat(userRepository.existsByEmail("harshita@gmail.com")).isTrue();
    }

    @Test
    void existsByEmail_ShouldReturnFalse_WhenNotExists() {
        assertThat(userRepository.existsByEmail("notexist@gmail.com")).isFalse();
    }

    @Test
    void findAllByRole_ShouldReturnDrivers() {
        List<User> drivers = userRepository.findAllByRole(Role.DRIVER);
        assertThat(drivers).hasSize(1);
        assertThat(drivers.get(0).getRole()).isEqualTo(Role.DRIVER);
    }

    @Test
    void findByVehiclePlate_ShouldReturnUser() {
        Optional<User> found = userRepository.findByVehiclePlate("MH01AB1234");
        assertThat(found).isPresent();
    }

    @Test
    void findByIsActive_ShouldReturnActiveUsers() {
        List<User> activeUsers = userRepository.findByIsActive(true);
        assertThat(activeUsers).isNotEmpty();
    }
}
