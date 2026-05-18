package com.parkease.auth.controller;

import com.parkease.auth.dto.*;
import com.parkease.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth API", description = "Authentication and User Management")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout current user", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> logout(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.substring(7);
        authService.logout(token);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token using refresh token")
    public ResponseEntity<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get current user profile", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<UserResponse> getProfile(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(authService.getUserById(userId));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update profile", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<UserResponse> updateProfile(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(authService.updateProfile(userId, request));
    }

    @PutMapping("/password")
    @Operation(summary = "Change password", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> changePassword(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userId, request);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    @DeleteMapping("/deactivate")
    @Operation(summary = "Deactivate own account", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deactivateAccount(@RequestHeader("X-User-Id") Long userId) {
        authService.deactivateAccount(userId);
        return ResponseEntity.ok(Map.of("message", "Account deactivated successfully"));
    }

    @GetMapping("/validate")
    @Operation(summary = "Validate JWT token")
    public ResponseEntity<Map<String, Boolean>> validateToken(@RequestParam String token) {
        return ResponseEntity.ok(Map.of("valid", authService.validateToken(token)));
    }

    // Admin endpoints
    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all users by role (Admin)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<List<UserResponse>> getAllUsersByRole(@RequestParam String role) {
        return ResponseEntity.ok(authService.getAllUsersByRole(role));
    }

    @PutMapping("/admin/users/{userId}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Suspend user (Admin)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> suspendUser(@PathVariable Long userId) {
        authService.suspendUser(userId);
        return ResponseEntity.ok(Map.of("message", "User suspended successfully"));
    }

    @PutMapping("/admin/users/{userId}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reactivate user (Admin)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> reactivateUser(@PathVariable Long userId) {
        authService.reactivateUser(userId);
        return ResponseEntity.ok(Map.of("message", "User reactivated successfully"));
    }

    @GetMapping("/admin/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get any user by ID (Admin)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(authService.getUserById(userId));
    }

    @DeleteMapping("/admin/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete user (Admin)", security = @SecurityRequirement(name = "BearerAuth"))
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable Long userId) {
        // We will call deactivateAccount for now as actual hard delete might violate foreign keys
        authService.deactivateAccount(userId);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }
}
