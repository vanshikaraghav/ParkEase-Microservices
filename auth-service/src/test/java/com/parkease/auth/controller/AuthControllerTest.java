package com.parkease.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.auth.dto.*;
import com.parkease.auth.entity.Role;
import com.parkease.auth.exception.GlobalExceptionHandler;
import com.parkease.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockBean private AuthService authService;
    @MockBean private com.parkease.auth.security.JwtUtil jwtUtil;
    @MockBean private com.parkease.auth.security.CustomUserDetailsService customUserDetailsService;

    @Test
    void register_ShouldReturn201_WithValidRequest() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Harshita Agrawal");
        request.setEmail("harshita@gmail.com");
        request.setPassword("Password@123");
        request.setRole(Role.DRIVER);

        AuthResponse response = AuthResponse.builder()
                .accessToken("access-token")
                .email("harshita@gmail.com")
                .role(Role.DRIVER)
                .build();

        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.role").value("DRIVER"));
    }

    @Test
    void register_ShouldReturn400_WithInvalidEmail() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test");
        request.setEmail("not-an-email");
        request.setPassword("Password@123");
        request.setRole(Role.DRIVER);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_ShouldReturn200_WithValidCredentials() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("harshita@gmail.com");
        request.setPassword("Password@123");

        AuthResponse response = AuthResponse.builder()
                .accessToken("access-token")
                .email("harshita@gmail.com")
                .build();

        when(authService.login(any(LoginRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAdminUsers_ShouldReturn200_ForAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/auth/admin/users")
                        .param("role", "DRIVER"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "DRIVER")
    void getAdminUsers_ShouldReturn403_ForDriver() throws Exception {
        mockMvc.perform(get("/api/v1/auth/admin/users")
                        .param("role", "DRIVER"))
                .andExpect(status().isForbidden());
    }
}
