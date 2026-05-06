package com.capstoneproject.controller;

import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.service.PasswordResetService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PasswordResetService passwordResetService;

    @Test
    void forgotPassword_whenEmailValid_returns200WithGenericMessage() throws Exception {
        doNothing().when(passwordResetService).requestReset(eq("a@b.com"));

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "a@b.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(
                        "If an account exists for this email, a password reset link has been sent."));

        verify(passwordResetService).requestReset("a@b.com");
    }

    @Test
    void forgotPassword_whenEmailMissing_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forgotPassword_whenEmailMalformed_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "not-an-email"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_whenRequestValid_returns200() throws Exception {
        doNothing().when(passwordResetService).resetPassword(eq("tok"), eq("Strong#1Pass"));

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", "tok", "newPassword", "Strong#1Pass"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password has been reset successfully."));
    }

    @Test
    void resetPassword_whenServiceRejects_returns400WithMessage() throws Exception {
        doThrow(new ValidationException("This reset link has expired. Please request a new one."))
                .when(passwordResetService).resetPassword(eq("expired"), eq("Strong#1Pass"));

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", "expired", "newPassword", "Strong#1Pass"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "This reset link has expired. Please request a new one."));
    }

    @Test
    void resetPassword_whenPasswordTooShort_returns400FromBeanValidation() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", "tok", "newPassword", "short"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_whenTokenMissing_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("newPassword", "Strong#1Pass"))))
                .andExpect(status().isBadRequest());
    }
}
