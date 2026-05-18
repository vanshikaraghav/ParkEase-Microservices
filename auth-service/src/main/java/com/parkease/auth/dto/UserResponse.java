package com.parkease.auth.dto;

import com.parkease.auth.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private Role role;
    private String vehiclePlate;
    private Boolean isActive;
    private String profilePicUrl;
    private LocalDateTime createdAt;
}
