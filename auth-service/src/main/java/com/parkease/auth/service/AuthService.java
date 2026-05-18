package com.parkease.auth.service;

import com.parkease.auth.dto.*;
import com.parkease.auth.entity.User;

import java.util.List;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    void logout(String token);

    AuthResponse refreshToken(RefreshTokenRequest request);

    UserResponse getUserByEmail(String email);

    UserResponse getUserById(Long userId);

    UserResponse updateProfile(Long userId, ProfileUpdateRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    void deactivateAccount(Long userId);

    List<UserResponse> getAllUsersByRole(String role);

    void suspendUser(Long userId);

    void reactivateUser(Long userId);

    boolean validateToken(String token);
}
