package com.capstoneproject.controller;

import com.capstoneproject.dto.AuthResponse;
import com.capstoneproject.dto.GoogleLoginRequest;
import com.capstoneproject.dto.LoginRequest;
import com.capstoneproject.dto.RegisterRequest;
import com.capstoneproject.dto.RegisterResponse;
import com.capstoneproject.dto.ResendVerificationRequest;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.service.AuthService;
import com.capstoneproject.service.EmailVerificationService;
import com.capstoneproject.service.TaxProfileService;
import com.capstoneproject.service.UserService;
import com.capstoneproject.util.JwtUtil;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final Duration ACCESS_TOKEN_MAX_AGE = Duration.ofHours(1);

    private final AuthService authService;
    private final UserService userService;
    private final TaxProfileService taxProfileService;
    private final EmailVerificationService emailVerificationService;
    private final JwtUtil jwtUtil;
    private final boolean secureCookies;

    public AuthController(AuthService authService,
                          UserService userService,
                          TaxProfileService taxProfileService,
                          EmailVerificationService emailVerificationService,
                          JwtUtil jwtUtil,
                          @Value("${app.cookie.secure:false}") boolean secureCookies) {
        this.authService = authService;
        this.userService = userService;
        this.taxProfileService = taxProfileService;
        this.emailVerificationService = emailVerificationService;
        this.jwtUtil = jwtUtil;
        this.secureCookies = secureCookies;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = userService.register(request);
        log.info("Registration succeeded for userId={}", user.getUserId());
        RegisterResponse body = new RegisterResponse(
                user.getUserId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole(),
                user.getCreatedAt()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletResponse response) {
        User user = authService.authenticateWithEmail(request.email(), request.password());
        return handleSuccessfulAuth(user, response);
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request,
                                                    HttpServletResponse response) {
        User user = authService.authenticateWithGoogle(request.idToken());
        return handleSuccessfulAuth(user, response);
    }

    @GetMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@RequestParam("token") String token) {
        emailVerificationService.verifyToken(token);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<Void> resendVerification(@Valid @RequestBody ResendVerificationRequest request) {
        emailVerificationService.resendVerificationEmail(request.email());
        // Return 204 regardless of whether the email exists / is already verified.
        // Mirrors the forgot-password flow's enumeration-resistant contract.
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        clearAccessTokenCookie(response);
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new AuthFailedException("Not authenticated");
        }

        User user = authService.getUserById(userId);
        return ResponseEntity.ok(toAuthResponse(user));
    }

    private ResponseEntity<AuthResponse> handleSuccessfulAuth(User user,
                                                              HttpServletResponse response) {
        String accessToken = jwtUtil.generateAccessToken(user.getUserId(), user.getEmail());
        addAccessTokenCookie(response, accessToken);
        return ResponseEntity.ok(toAuthResponse(user));
    }

    private void addAccessTokenCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE, token)
                .httpOnly(true)
                .secure(secureCookies)
                .path("/")
                .maxAge(ACCESS_TOKEN_MAX_AGE)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearAccessTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE, "")
                .httpOnly(true)
                .secure(secureCookies)
                .path("/")
                .maxAge(Duration.ZERO)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private AuthResponse toAuthResponse(User user) {
        boolean hasTaxProfile = taxProfileService.userHasAnyProfile(user.getUserId());
        return new AuthResponse(
                user.getUserId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                hasTaxProfile
        );
    }
}