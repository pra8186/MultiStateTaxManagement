package com.capstoneproject.util;

import com.capstoneproject.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Component
public class JwtUtil {

    private static final String VERIFICATION_PURPOSE = "email-verification";

    private final SecretKey signingKey;
    private final SecretKey verificationSigningKey;
    private final long accessExpirationMs;
    private final long verificationExpirationMs;

    private static final int MIN_SECRET_LENGTH = 32;

    public JwtUtil(JwtProperties props) {
        this.signingKey = buildKey(props.secret(), "JWT_SECRET");
        this.verificationSigningKey = buildKey(props.verificationSecret(), "JWT_VERIFICATION_SECRET");
        this.accessExpirationMs = props.accessExpirationMs();
        this.verificationExpirationMs = props.verificationExpirationMs();
    }

    public String generateAccessToken(UUID userId, String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessExpirationMs);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String generateVerificationToken(UUID userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + verificationExpirationMs);

        return Jwts.builder()
                .subject(userId.toString())
                .claim("purpose", VERIFICATION_PURPOSE)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(verificationSigningKey, Jwts.SIG.HS256)
                .compact();
    }

    public UUID extractUserId(String token) {
        Claims claims = parseClaimsOrThrow(token);
        return UUID.fromString(claims.getSubject());
    }

    public String extractEmail(String token) {
        Claims claims = parseClaimsOrThrow(token);
        return claims.get("email", String.class);
    }

    /**
     * Parses and validates the token, returning the claims if valid.
     */
    public Optional<Claims> parseClaims(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * Parses a verification token. Returns the claims only if the signature,
     * expiry, and purpose claim all check out.
     */
    public Optional<Claims> parseVerificationClaims(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(verificationSigningKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!VERIFICATION_PURPOSE.equals(claims.get("purpose"))) {
                return Optional.empty();
            }
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public boolean isValid(String token) {
        return parseClaims(token).isPresent();
    }

    private Claims parseClaimsOrThrow(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private static SecretKey buildKey(String secret, String envVarName) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(envVarName + " is not configured. Set it in .env");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    envVarName + " must be at least " + MIN_SECRET_LENGTH + " bytes");
        }
        return Keys.hmacShaKeyFor(secretBytes);
    }
}