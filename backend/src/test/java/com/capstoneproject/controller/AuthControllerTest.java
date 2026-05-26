package com.capstoneproject.controller;

import com.capstoneproject.entity.Role;
import com.capstoneproject.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import com.capstoneproject.exception.DuplicateEmailException;
import com.capstoneproject.exception.DuplicateSsnException;
import com.capstoneproject.exception.GlobalExceptionHandler;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.service.AuthService;
import com.capstoneproject.service.EmailVerificationService;
import com.capstoneproject.service.TaxProfileService;
import com.capstoneproject.service.UserService;
import com.capstoneproject.util.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private AuthService authService;

    @MockBean
    private TaxProfileService taxProfileService;

    @MockBean
    private EmailVerificationService emailVerificationService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserRepository userRepository;

    private Map<String, Object> validRequestBody() {
        Map<String, Object> body = new HashMap<>();
        body.put("email", "alice@example.com");
        body.put("password", "Password123");
        body.put("firstName", "Alice");
        body.put("lastName", "Doe");
        body.put("ssn", "123456789");
        return body;
    }

    private User stubUser() {
        // Use the 6-arg constructor for an explicit role; userId/createdAt remain null because
        // they are normally populated by JPA — the controller serializes whatever the service hands back.
        return new User("alice@example.com", "$2a$10$hashedpw", "Alice", "Doe", "ENC_SSN", Role.USER);
    }

    @Test
    void register_validRequest_returns201AndRegisterResponse() throws Exception {
        when(userService.register(any())).thenReturn(stubUser());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequestBody())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.firstName").value("Alice"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void register_missingEmail_returns400() throws Exception {
        Map<String, Object> body = validRequestBody();
        body.remove("email");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_invalidEmailFormat_returns400() throws Exception {
        Map<String, Object> body = validRequestBody();
        body.put("email", "not-an-email");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_passwordTooShort_returns400() throws Exception {
        Map<String, Object> body = validRequestBody();
        body.put("password", "Short1");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_invalidSsnFormat_returns400() throws Exception {
        Map<String, Object> body = validRequestBody();
        body.put("ssn", "12345");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        when(userService.register(any()))
                .thenThrow(new DuplicateEmailException("Email already exists: alice@example.com"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequestBody())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Duplicate Email"));
    }

    @Test
    void register_duplicateSsn_returns409WithDuplicateSsnError() throws Exception {
        when(userService.register(any()))
                .thenThrow(new DuplicateSsnException("SSN already registered"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequestBody())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Duplicate SSN"))
                .andExpect(jsonPath("$.message").value("SSN already registered"));
    }

    @Test
    void register_dataIntegrityViolation_returns409WithGenericMessage() throws Exception {
        when(userService.register(any()))
                .thenThrow(new DataIntegrityViolationException("constraint violation: idx_users_some_unique"));

        String responseBody = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequestBody())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Data Conflict"))
                .andReturn().getResponse().getContentAsString();

        // The sanitized message must NOT leak constraint names or SQL detail.
        assert !responseBody.contains("idx_users_some_unique") : "leaked constraint name: " + responseBody;
        assert !responseBody.contains("constraint violation") : "leaked DB error text: " + responseBody;
    }

    @Test
    void register_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Malformed Request"));
    }

    @Test
    void register_validationErrors_returns400WithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("required")));
    }

    @Test
    void register_responseDoesNotContainPasswordOrSsn() throws Exception {
        when(userService.register(any())).thenReturn(stubUser());

        String responseBody = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequestBody())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        // Response must not leak any sensitive fields, regardless of casing or naming.
        String lower = responseBody.toLowerCase();
        assert !lower.contains("password") : "response leaked password field: " + responseBody;
        assert !lower.contains("ssn") : "response leaked ssn field: " + responseBody;
    }

    @Test
    void login_userWithExistingTaxProfile_returnsHasTaxProfileTrue() throws Exception {
        User user = stubUser();
        when(authService.authenticateWithEmail(any(), any())).thenReturn(user);
        when(taxProfileService.userHasAnyProfile(user.getUserId())).thenReturn(true);

        Map<String, Object> body = new HashMap<>();
        body.put("email", "alice@example.com");
        body.put("password", "Password123");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasTaxProfile").value(true));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void me_userWithExistingTaxProfile_returnsHasTaxProfileTrue() throws Exception {
        User user = stubUser();
        UUID userId = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
        when(authService.getUserById(userId)).thenReturn(user);
        when(taxProfileService.userHasAnyProfile(user.getUserId())).thenReturn(true);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasTaxProfile").value(true));
    }

    @Test
    void me_userWithoutTaxProfile_returnsHasTaxProfileFalse() throws Exception {
        User user = stubUser();
        UUID userId = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, Collections.emptyList()));
        when(authService.getUserById(userId)).thenReturn(user);
        when(taxProfileService.userHasAnyProfile(user.getUserId())).thenReturn(false);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasTaxProfile").value(false));
    }

    @Test
    void login_userWithoutTaxProfile_returnsHasTaxProfileFalse() throws Exception {
        User user = stubUser();
        when(authService.authenticateWithEmail(any(), any())).thenReturn(user);
        when(taxProfileService.userHasAnyProfile(user.getUserId())).thenReturn(false);

        Map<String, Object> body = new HashMap<>();
        body.put("email", "alice@example.com");
        body.put("password", "Password123");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasTaxProfile").value(false));
    }
}