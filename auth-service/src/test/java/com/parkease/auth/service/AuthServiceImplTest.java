package com.parkease.auth.service;

import com.parkease.auth.dto.*;
import com.parkease.auth.entity.Role;
import com.parkease.auth.entity.User;
import com.parkease.auth.exception.InvalidCredentialsException;
import com.parkease.auth.exception.UserAlreadyExistsException;
import com.parkease.auth.exception.UserNotFoundException;
import com.parkease.auth.repository.UserRepository;
import com.parkease.auth.security.JwtUtil;
import com.parkease.auth.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthServiceImpl Unit Tests")
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private AuthServiceImpl authService;

    // ── shared fixtures ──────────────────────────────────────────────────────
    private User activeUser;
    private static final String EMAIL    = "john@test.com";
    private static final String PASSWORD = "raw-pass";
    private static final String HASH     = "hashed-pass";
    private static final String ACCESS   = "access-token";
    private static final String REFRESH  = "refresh-token";
    private static final Long   USER_ID  = 1L;
    private static final Long   EXPIRY   = 86400000L;

    @BeforeEach
    void setUp() {
        activeUser = User.builder()
                .userId(USER_ID)
                .fullName("John Doe")
                .email(EMAIL)
                .passwordHash(HASH)
                .role(Role.DRIVER)
                .isActive(true)
                .provider("LOCAL")
                .build();

        // default JWT stubs
        lenient().when(jwtUtil.generateAccessToken(anyString(), anyString(), anyLong())).thenReturn(ACCESS);
        lenient().when(jwtUtil.generateRefreshToken(anyString())).thenReturn(REFRESH);
        lenient().when(jwtUtil.getAccessTokenExpiry()).thenReturn(EXPIRY);

        // redis stubs
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    // ════════════════════════════════════════════════════════════════════════
    // register
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("register()")
    class Register {

        private RegisterRequest buildRequest() {
            RegisterRequest req = new RegisterRequest();
            req.setFullName("John Doe");
            req.setEmail(EMAIL);
            req.setPassword(PASSWORD);
            req.setRole(Role.DRIVER);
            req.setPhone("9999999999");
            return req;
        }

        @Test
        @DisplayName("Should register user and return AuthResponse with tokens")
        void shouldRegisterSuccessfully() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            AuthResponse response = authService.register(buildRequest());

            assertThat(response.getAccessToken()).isEqualTo(ACCESS);
            assertThat(response.getRefreshToken()).isEqualTo(REFRESH);
            assertThat(response.getEmail()).isEqualTo(EMAIL);
            assertThat(response.getRole()).isEqualTo(Role.DRIVER);
            assertThat(response.getTokenType()).isEqualTo("Bearer");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("Should throw UserAlreadyExistsException when email is taken")
        void shouldThrowWhenEmailExists() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

            assertThatThrownBy(() -> authService.register(buildRequest()))
                    .isInstanceOf(UserAlreadyExistsException.class)
                    .hasMessageContaining(EMAIL);

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should still return response even if Redis fails")
        void shouldSucceedWhenRedisThrows() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
            when(userRepository.save(any(User.class))).thenReturn(activeUser);
            doThrow(new RuntimeException("Redis down")).when(valueOperations)
                    .set(anyString(), any(), anyLong(), any());

            AuthResponse response = authService.register(buildRequest());

            assertThat(response.getAccessToken()).isEqualTo(ACCESS);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // login
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("login()")
    class Login {

        private LoginRequest buildRequest() {
            LoginRequest req = new LoginRequest();
            req.setEmail(EMAIL);
            req.setPassword(PASSWORD);
            return req;
        }

        @Test
        @DisplayName("Should return AuthResponse on valid credentials")
        void shouldLoginSuccessfully() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));
            when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);

            AuthResponse response = authService.login(buildRequest());

            assertThat(response.getEmail()).isEqualTo(EMAIL);
            assertThat(response.getAccessToken()).isEqualTo(ACCESS);
            assertThat(response.getUserId()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException for unknown email")
        void shouldThrowWhenEmailNotFound() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(buildRequest()))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException when user is deactivated")
        void shouldThrowWhenUserInactive() {
            activeUser.setIsActive(false);
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));

            assertThatThrownBy(() -> authService.login(buildRequest()))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessageContaining("deactivated");
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException on wrong password")
        void shouldThrowWhenWrongPassword() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));
            when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(false);

            assertThatThrownBy(() -> authService.login(buildRequest()))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // logout
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("logout()")
    class Logout {

        @Test
        @DisplayName("Should blacklist token and delete refresh token from Redis")
        void shouldLogoutAndBlacklist() {
            Date futureDate = new Date(System.currentTimeMillis() + 3600_000);
            when(jwtUtil.extractUsername(ACCESS)).thenReturn(EMAIL);
            when(jwtUtil.extractExpiration(ACCESS)).thenReturn(futureDate);
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));

            authService.logout(ACCESS);

            verify(valueOperations).set(contains("blacklist:"), eq("blacklisted"), anyLong(), any());
            verify(redisTemplate).delete(contains("refresh:"));
            verify(redisTemplate).delete(contains("session:"));
        }

        @Test
        @DisplayName("Should skip blacklisting if token is already expired")
        void shouldSkipBlacklistForExpiredToken() {
            Date pastDate = new Date(System.currentTimeMillis() - 1000);
            when(jwtUtil.extractUsername(ACCESS)).thenReturn(EMAIL);
            when(jwtUtil.extractExpiration(ACCESS)).thenReturn(pastDate);
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            authService.logout(ACCESS);

            verify(valueOperations, never()).set(contains("blacklist:"), any(), anyLong(), any());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // refreshToken
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("refreshToken()")
    class RefreshToken {

        private RefreshTokenRequest buildRequest() {
            RefreshTokenRequest req = new RefreshTokenRequest();
            req.setRefreshToken(REFRESH);
            return req;
        }

        @Test
        @DisplayName("Should return new tokens when refresh token matches Redis")
        void shouldRefreshSuccessfully() {
            when(jwtUtil.extractUsername(REFRESH)).thenReturn(EMAIL);
            when(valueOperations.get("refresh:" + EMAIL)).thenReturn(REFRESH);
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));
            when(jwtUtil.generateAccessToken(EMAIL, "DRIVER", USER_ID)).thenReturn("new-access");
            when(jwtUtil.generateRefreshToken(EMAIL)).thenReturn("new-refresh");
            when(jwtUtil.getAccessTokenExpiry()).thenReturn(EXPIRY);

            AuthResponse response = authService.refreshToken(buildRequest());

            assertThat(response.getAccessToken()).isEqualTo("new-access");
            assertThat(response.getRefreshToken()).isEqualTo("new-refresh");
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException when token not in Redis")
        void shouldThrowWhenTokenMismatch() {
            when(jwtUtil.extractUsername(REFRESH)).thenReturn(EMAIL);
            when(valueOperations.get("refresh:" + EMAIL)).thenReturn("other-token");

            assertThatThrownBy(() -> authService.refreshToken(buildRequest()))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessageContaining("mismatch");
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException when email is null")
        void shouldThrowWhenEmailNull() {
            when(jwtUtil.extractUsername(REFRESH)).thenReturn(null);

            assertThatThrownBy(() -> authService.refreshToken(buildRequest()))
                    .isInstanceOf(InvalidCredentialsException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getUserByEmail
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getUserByEmail()")
    class GetUserByEmail {

        @Test
        @DisplayName("Should return UserResponse for existing email")
        void shouldReturnUser() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(activeUser));

            UserResponse response = authService.getUserByEmail(EMAIL);

            assertThat(response.getEmail()).isEqualTo(EMAIL);
            assertThat(response.getFullName()).isEqualTo("John Doe");
            assertThat(response.getRole()).isEqualTo(Role.DRIVER);
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown email")
        void shouldThrowWhenNotFound() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.getUserByEmail(EMAIL))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getUserById
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getUserById()")
    class GetUserById {

        @Test
        @DisplayName("Should return UserResponse for existing ID")
        void shouldReturnUser() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));

            UserResponse response = authService.getUserById(USER_ID);

            assertThat(response.getUserId()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown ID")
        void shouldThrowWhenNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.getUserById(USER_ID))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // updateProfile
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("updateProfile()")
    class UpdateProfile {

        @Test
        @DisplayName("Should update non-null fields and return updated UserResponse")
        void shouldUpdateProfile() {
            ProfileUpdateRequest req = new ProfileUpdateRequest();
            req.setFullName("Jane Doe");
            req.setPhone("8888888888");

            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            UserResponse response = authService.updateProfile(USER_ID, req);

            assertThat(response.getFullName()).isEqualTo("Jane Doe");
            assertThat(response.getPhone()).isEqualTo("8888888888");
        }

        @Test
        @DisplayName("Should not overwrite fields with null values")
        void shouldIgnoreNullFields() {
            ProfileUpdateRequest req = new ProfileUpdateRequest(); // all nulls

            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            UserResponse response = authService.updateProfile(USER_ID, req);

            assertThat(response.getFullName()).isEqualTo("John Doe"); // unchanged
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown user")
        void shouldThrowWhenNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.updateProfile(USER_ID, new ProfileUpdateRequest()))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // changePassword
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("changePassword()")
    class ChangePassword {

        @Test
        @DisplayName("Should change password when current password matches")
        void shouldChangePassword() {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword(PASSWORD);
            req.setNewPassword("New@1234");

            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
            when(passwordEncoder.encode("New@1234")).thenReturn("new-hashed");
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            assertThatCode(() -> authService.changePassword(USER_ID, req))
                    .doesNotThrowAnyException();

            verify(passwordEncoder).encode("New@1234");
        }

        @Test
        @DisplayName("Should throw InvalidCredentialsException for wrong current password")
        void shouldThrowOnWrongCurrentPassword() {
            ChangePasswordRequest req = new ChangePasswordRequest();
            req.setCurrentPassword("wrong");
            req.setNewPassword("New@1234");

            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(passwordEncoder.matches("wrong", HASH)).thenReturn(false);

            assertThatThrownBy(() -> authService.changePassword(USER_ID, req))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessageContaining("incorrect");
        }

        @Test
        @DisplayName("Should throw UserNotFoundException when user not found")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.changePassword(USER_ID, new ChangePasswordRequest()))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // deactivateAccount
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("deactivateAccount()")
    class DeactivateAccount {

        @Test
        @DisplayName("Should set isActive = false and delete session from Redis")
        void shouldDeactivateAccount() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            authService.deactivateAccount(USER_ID);

            assertThat(activeUser.getIsActive()).isFalse();
            verify(redisTemplate).delete("session:" + USER_ID);
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown user")
        void shouldThrowWhenNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.deactivateAccount(USER_ID))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // getAllUsersByRole
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("getAllUsersByRole()")
    class GetAllUsersByRole {

        @Test
        @DisplayName("Should return list of UserResponse for given role")
        void shouldReturnUsers() {
            when(userRepository.findAllByRole(Role.DRIVER)).thenReturn(List.of(activeUser));

            List<UserResponse> result = authService.getAllUsersByRole("DRIVER");

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getRole()).isEqualTo(Role.DRIVER);
        }

        @Test
        @DisplayName("Should return empty list when no users with that role")
        void shouldReturnEmptyList() {
            when(userRepository.findAllByRole(Role.ADMIN)).thenReturn(List.of());

            List<UserResponse> result = authService.getAllUsersByRole("ADMIN");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException for invalid role string")
        void shouldThrowForInvalidRole() {
            assertThatThrownBy(() -> authService.getAllUsersByRole("INVALID_ROLE"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // suspendUser
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("suspendUser()")
    class SuspendUser {

        @Test
        @DisplayName("Should set isActive = false and delete session")
        void shouldSuspendUser() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            authService.suspendUser(USER_ID);

            assertThat(activeUser.getIsActive()).isFalse();
            verify(redisTemplate).delete("session:" + USER_ID);
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown user")
        void shouldThrowWhenNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.suspendUser(USER_ID))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // reactivateUser
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("reactivateUser()")
    class ReactivateUser {

        @Test
        @DisplayName("Should set isActive = true")
        void shouldReactivateUser() {
            activeUser.setIsActive(false);
            when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            authService.reactivateUser(USER_ID);

            assertThat(activeUser.getIsActive()).isTrue();
        }

        @Test
        @DisplayName("Should throw UserNotFoundException for unknown user")
        void shouldThrowWhenNotFound() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.reactivateUser(USER_ID))
                    .isInstanceOf(UserNotFoundException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // validateToken
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("validateToken()")
    class ValidateToken {

        @Test
        @DisplayName("Should return true for valid non-blacklisted token")
        void shouldReturnTrueForValidToken() {
            when(redisTemplate.hasKey("blacklist:" + ACCESS)).thenReturn(false);
            when(jwtUtil.extractUsername(ACCESS)).thenReturn(EMAIL);
            when(jwtUtil.isTokenValid(ACCESS, EMAIL)).thenReturn(true);

            assertThat(authService.validateToken(ACCESS)).isTrue();
        }

        @Test
        @DisplayName("Should return false for blacklisted token")
        void shouldReturnFalseForBlacklisted() {
            when(redisTemplate.hasKey("blacklist:" + ACCESS)).thenReturn(true);

            assertThat(authService.validateToken(ACCESS)).isFalse();
        }

        @Test
        @DisplayName("Should return false when token validation throws exception")
        void shouldReturnFalseOnException() {
            when(redisTemplate.hasKey(anyString())).thenReturn(false);
            when(jwtUtil.extractUsername(ACCESS)).thenThrow(new RuntimeException("bad token"));

            assertThat(authService.validateToken(ACCESS)).isFalse();
        }

        @Test
        @DisplayName("Should return false when Redis is down but token itself is invalid")
        void shouldReturnFalseWhenRedisDownAndTokenInvalid() {
            when(redisTemplate.hasKey(anyString())).thenThrow(new RuntimeException("Redis error"));
            when(jwtUtil.extractUsername(ACCESS)).thenReturn(EMAIL);
            when(jwtUtil.isTokenValid(ACCESS, EMAIL)).thenReturn(false);

            assertThat(authService.validateToken(ACCESS)).isFalse();
        }
    }
}
