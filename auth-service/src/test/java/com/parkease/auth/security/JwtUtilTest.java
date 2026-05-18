package com.parkease.auth.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "parkease-super-secret-jwt-key-2026-minimum-256-bits-long-for-hs256");
        ReflectionTestUtils.setField(jwtUtil, "accessTokenExpiry", 86400000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshTokenExpiry", 604800000L);
    }

    @Test
    void generateAccessToken_ShouldReturnNonNullToken() {
        String token = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        assertThat(token).isNotNull().isNotEmpty();
    }

    @Test
    void extractUsername_ShouldReturnCorrectEmail() {
        String token = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        String email = jwtUtil.extractUsername(token);
        assertThat(email).isEqualTo("harshita@gmail.com");
    }

    @Test
    void extractRole_ShouldReturnCorrectRole() {
        String token = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        String role = jwtUtil.extractRole(token);
        assertThat(role).isEqualTo("DRIVER");
    }

    @Test
    void isTokenValid_ShouldReturnTrue_ForValidToken() {
        String token = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        assertThat(jwtUtil.isTokenValid(token, "harshita@gmail.com")).isTrue();
    }

    @Test
    void isTokenValid_ShouldReturnFalse_ForWrongUser() {
        String token = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        assertThat(jwtUtil.isTokenValid(token, "other@gmail.com")).isFalse();
    }

    @Test
    void generateRefreshToken_ShouldReturnDifferentFromAccess() {
        String access = jwtUtil.generateAccessToken("harshita@gmail.com", "DRIVER", 1L);
        String refresh = jwtUtil.generateRefreshToken("harshita@gmail.com");
        assertThat(access).isNotEqualTo(refresh);
    }
}
