package com.capstoneproject.controller;

import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.filter.JwtAuthenticationFilter;
import com.capstoneproject.service.TaxProfileService;
import com.capstoneproject.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaxProfileController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaxProfileControllerEditProfileTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaxProfileService taxProfileService;

    @MockitoBean
    private com.capstoneproject.repository.StateRepository stateRepository;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void editProfile_whenWindowIsLive_returns200WithEmptyBody() throws Exception {
        UUID userId = UUID.randomUUID();
        doNothing().when(taxProfileService).assertEditProfileAllowed(userId);

        mockMvc.perform(get("/api/v1/profiles/edit_profile")
                        .param("userId", userId.toString()))
                .andExpect(status().isOk());

        verify(taxProfileService).assertEditProfileAllowed(userId);
    }

    @Test
    void editProfile_whenWindowNotLiveYet_returns400() throws Exception {
        UUID userId = UUID.randomUUID();
        doThrow(new ValidationException("Update duration is not live yet."))
                .when(taxProfileService).assertEditProfileAllowed(userId);

        mockMvc.perform(get("/api/v1/profiles/edit_profile")
                        .param("userId", userId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Update duration is not live yet."));
    }

    @Test
    void editProfile_whenWindowAlreadyPassed_returns400() throws Exception {
        UUID userId = UUID.randomUUID();
        doThrow(new ValidationException("Update duration has already passed."))
                .when(taxProfileService).assertEditProfileAllowed(userId);

        mockMvc.perform(get("/api/v1/profiles/edit_profile")
                        .param("userId", userId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Update duration has already passed."));
    }
}
