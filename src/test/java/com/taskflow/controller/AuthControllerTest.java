package com.taskflow.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.dto.AuthDtos.AuthResponse;
import com.taskflow.dto.AuthDtos.LoginRequest;
import com.taskflow.dto.AuthDtos.RegisterRequest;
import com.taskflow.entity.User;
import com.taskflow.exception.ConflictException;
import com.taskflow.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("AuthController Tests")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    private RegisterRequest validRegisterRequest;
    private LoginRequest validLoginRequest;
    private AuthResponse mockAuthResponse;

    @BeforeEach
    void setUp() {
        validRegisterRequest = new RegisterRequest(
                "John Doe",
                "john@example.com",
                "password123"
        );

        validLoginRequest = new LoginRequest(
                "john@example.com",
                "password123"
        );

        mockAuthResponse = AuthResponse.of(
                "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9",
                "john@example.com",
                "John Doe"
        );
    }

    // ==================== Register Endpoint Tests ====================

    @Test
    @DisplayName("Should register user successfully with valid data")
    void testRegisterSuccess() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenReturn(mockAuthResponse);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.tokenType", equalTo("Bearer")))
                .andExpect(jsonPath("$.email", equalTo("john@example.com")))
                .andExpect(jsonPath("$.name", equalTo("John Doe")));

        verify(authService, times(1)).register(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("Should return 409 Conflict when email already exists")
    void testRegisterWithDuplicateEmail() throws Exception {
        when(authService.register(any(RegisterRequest.class)))
                .thenThrow(new ConflictException("An account with this email already exists"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRegisterRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("An account with this email already exists")));

        verify(authService, times(1)).register(any(RegisterRequest.class));
    }

    @Test
    @DisplayName("Should reject registration with invalid email format")
    void testRegisterWithInvalidEmail() throws Exception {
        RegisterRequest invalidEmailRequest = new RegisterRequest(
                "John Doe",
                "invalid-email",
                "password123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidEmailRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with password less than 8 characters")
    void testRegisterWithShortPassword() throws Exception {
        RegisterRequest shortPasswordRequest = new RegisterRequest(
                "John Doe",
                "john@example.com",
                "pass123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(shortPasswordRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with missing name")
    void testRegisterWithMissingName() throws Exception {
        RegisterRequest missingNameRequest = new RegisterRequest(
                "",
                "john@example.com",
                "password123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingNameRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with missing email")
    void testRegisterWithMissingEmail() throws Exception {
        RegisterRequest missingEmailRequest = new RegisterRequest(
                "John Doe",
                "",
                "password123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingEmailRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with missing password")
    void testRegisterWithMissingPassword() throws Exception {
        String jsonRequest = """
                {
                    "name": "John Doe",
                    "email": "john@example.com"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with empty request body")
    void testRegisterWithEmptyBody() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should reject registration with null email")
    void testRegisterWithNullEmail() throws Exception {
        String jsonRequest = """
                {
                    "name": "John Doe",
                    "email": null,
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    // ==================== Login Endpoint Tests ====================

    @Test
    @DisplayName("Should login user successfully with valid credentials")
    void testLoginSuccess() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(mockAuthResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLoginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.tokenType", equalTo("Bearer")))
                .andExpect(jsonPath("$.email", equalTo("john@example.com")))
                .andExpect(jsonPath("$.name", equalTo("John Doe")));

        verify(authService, times(1)).login(any(LoginRequest.class));
    }

    @Test
    @DisplayName("Should return 401 Unauthorized with invalid credentials")
    void testLoginWithInvalidCredentials() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLoginRequest)))
                .andExpect(status().isUnauthorized());

        verify(authService, times(1)).login(any(LoginRequest.class));
    }

    @Test
    @DisplayName("Should reject login with invalid email format")
    void testLoginWithInvalidEmail() throws Exception {
        LoginRequest invalidEmailRequest = new LoginRequest(
                "invalid-email",
                "password123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidEmailRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should reject login with missing email")
    void testLoginWithMissingEmail() throws Exception {
        LoginRequest missingEmailRequest = new LoginRequest(
                "",
                "password123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(missingEmailRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should reject login with missing password")
    void testLoginWithMissingPassword() throws Exception {
        String jsonRequest = """
                {
                    "email": "john@example.com"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should reject login with empty password")
    void testLoginWithEmptyPassword() throws Exception {
        LoginRequest emptyPasswordRequest = new LoginRequest(
                "john@example.com",
                ""
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyPasswordRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("validation failed")));

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should reject login with empty request body")
    void testLoginWithEmptyBody() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should reject login with null email")
    void testLoginWithNullEmail() throws Exception {
        String jsonRequest = """
                {
                    "email": null,
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonRequest))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    @DisplayName("Should handle service exceptions gracefully")
    void testLoginWithServiceException() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new IllegalStateException("User disappeared after authentication"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLoginRequest)))
                .andExpect(status().isInternalServerError());

        verify(authService, times(1)).login(any(LoginRequest.class));
    }

    @Test
    @DisplayName("Should handle wrong content type")
    void testRegisterWithWrongContentType() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("invalid"))
                .andExpect(status().isUnsupportedMediaType());

        verify(authService, never()).register(any());
    }

    @Test
    @DisplayName("Should handle malformed JSON")
    void testRegisterWithMalformedJson() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }
}
