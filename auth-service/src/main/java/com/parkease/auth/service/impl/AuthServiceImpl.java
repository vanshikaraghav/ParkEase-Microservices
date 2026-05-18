package com.parkease.auth.service.impl;

import com.parkease.auth.dto.*;
import com.parkease.auth.entity.Role;
import com.parkease.auth.entity.User;
import com.parkease.auth.exception.InvalidCredentialsException;
import com.parkease.auth.exception.UserAlreadyExistsException;
import com.parkease.auth.exception.UserNotFoundException;
import com.parkease.auth.repository.UserRepository;
import com.parkease.auth.security.JwtUtil;
import com.parkease.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String REFRESH_TOKEN_PREFIX = "refresh:";
    private static final String BLACKLIST_PREFIX = "blacklist:";

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("User already exists with email: " + request.getEmail());
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(request.getRole())
                .vehiclePlate(request.getVehiclePlate())
                .provider("LOCAL")
                .isActive(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully: {}", savedUser.getUserId());

        String accessToken = jwtUtil.generateAccessToken(savedUser.getEmail(), savedUser.getRole().name(), savedUser.getUserId());
        String refreshToken = jwtUtil.generateRefreshToken(savedUser.getEmail());

        // Store refresh token in Redis (Optional - fail-safe)
        try {
            redisTemplate.opsForValue().set(
                    REFRESH_TOKEN_PREFIX + savedUser.getEmail(),
                    refreshToken,
                    7, TimeUnit.DAYS
            );
        } catch (Exception e) {
            log.warn("Failed to store refresh token in Redis: {}", e.getMessage());
        }

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(savedUser.getUserId())
                .fullName(savedUser.getFullName())
                .email(savedUser.getEmail())
                .role(savedUser.getRole())
                .expiresIn(jwtUtil.getAccessTokenExpiry())
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("User login attempt: {}", request.getEmail());

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!user.getIsActive()) {
            throw new InvalidCredentialsException("Account is deactivated. Contact support.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("Password mismatch for user: {}", request.getEmail());
            throw new InvalidCredentialsException("Invalid email or password");
        }

        String accessToken = jwtUtil.generateAccessToken(user.getEmail(), user.getRole().name(), user.getUserId());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        // Store refresh token in Redis (Optional - fail-safe)
        try {
            redisTemplate.opsForValue().set(
                    REFRESH_TOKEN_PREFIX + user.getEmail(),
                    refreshToken,
                    7, TimeUnit.DAYS
            );

            // Store active session
            redisTemplate.opsForValue().set(
                    "session:" + user.getUserId(),
                    user.getEmail(),
                    24, TimeUnit.HOURS
            );
        } catch (Exception e) {
            log.warn("Failed to store session/refresh-token in Redis: {}", e.getMessage());
        }

        log.info("User logged in successfully: {}", user.getEmail());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .expiresIn(jwtUtil.getAccessTokenExpiry())
                .build();
    }

    @Override
    public void logout(String token) {
        log.info("User logout");
        String email = jwtUtil.extractUsername(token);
        // Blacklist the token
        long expiry = jwtUtil.extractExpiration(token).getTime() - System.currentTimeMillis();
        if (expiry > 0) {
            redisTemplate.opsForValue().set(BLACKLIST_PREFIX + token, "blacklisted", expiry, TimeUnit.MILLISECONDS);
        }
        // Remove refresh token from Redis
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + email);

        // Remove active session
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            redisTemplate.delete("session:" + user.getUserId());
        }
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        String email = jwtUtil.extractUsername(refreshToken);

        if (email == null) {
            throw new InvalidCredentialsException("Invalid refresh token");
        }

        String storedToken = (String) redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + email);
        if (!refreshToken.equals(storedToken)) {
            throw new InvalidCredentialsException("Refresh token mismatch or expired");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        String newAccessToken = jwtUtil.generateAccessToken(user.getEmail(), user.getRole().name(), user.getUserId());
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getEmail());

        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + email,
                newRefreshToken,
                7, TimeUnit.DAYS
        );

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .expiresIn(jwtUtil.getAccessTokenExpiry())
                .build();
    }

    @Override
    @Cacheable(value = "user-profiles", key = "#email")
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));
        return mapToUserResponse(user);
    }

    @Override
    @Cacheable(value = "user-profiles", key = "#userId")
    public UserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        return mapToUserResponse(user);
    }

    @Override
    @Transactional
    @CachePut(value = "user-profiles", key = "#userId")
    public UserResponse updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getVehiclePlate() != null) user.setVehiclePlate(request.getVehiclePlate());
        if (request.getProfilePicUrl() != null) user.setProfilePicUrl(request.getProfilePicUrl());

        User updated = userRepository.save(user);
        return mapToUserResponse(updated);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed for user: {}", userId);
    }

    @Override
    @Transactional
    @CacheEvict(value = "user-profiles", key = "#userId")
    public void deactivateAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        user.setIsActive(false);
        userRepository.save(user);
        redisTemplate.delete("session:" + userId);
        log.info("Account deactivated for user: {}", userId);
    }

    @Override
    public List<UserResponse> getAllUsersByRole(String role) {
        Role userRole = Role.valueOf(role.toUpperCase());
        return userRepository.findAllByRole(userRole)
                .stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CacheEvict(value = "user-profiles", key = "#userId")
    public void suspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        user.setIsActive(false);
        userRepository.save(user);
        redisTemplate.delete("session:" + userId);
        log.info("User suspended by admin: {}", userId);
    }

    @Override
    @Transactional
    @CacheEvict(value = "user-profiles", key = "#userId")
    public void reactivateUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + userId));
        user.setIsActive(true);
        userRepository.save(user);
        log.info("User reactivated by admin: {}", userId);
    }

    @Override
    public boolean validateToken(String token) {
        try {
            // Check blacklist
            Boolean isBlacklisted = false;
            try {
                isBlacklisted = redisTemplate.hasKey(BLACKLIST_PREFIX + token);
            } catch (Exception e) {
                log.warn("Redis unreachable during blacklist check: {}", e.getMessage());
            }

            if (Boolean.TRUE.equals(isBlacklisted)) return false;

            String email = jwtUtil.extractUsername(token);
            return email != null && jwtUtil.isTokenValid(token, email);
        } catch (Exception e) {
            log.error("Token validation error: {}", e.getMessage());
            return false;
        }
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .userId(user.getUserId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .vehiclePlate(user.getVehiclePlate())
                .isActive(user.getIsActive())
                .profilePicUrl(user.getProfilePicUrl())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
