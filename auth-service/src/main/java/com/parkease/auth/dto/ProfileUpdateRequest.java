package com.parkease.auth.dto;

import lombok.Data;

@Data
public class ProfileUpdateRequest {
    private String fullName;
    private String phone;
    private String vehiclePlate;
    private String profilePicUrl;
}
