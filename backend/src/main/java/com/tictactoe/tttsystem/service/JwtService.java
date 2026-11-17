package com.tictactoe.tttsystem.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import com.tictactoe.tttsystem.model.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    public static final String ACCESS_TOKEN_COOKIE_NAME = "access_token";
    private static final Duration DEFAULT_EXPIRATION = Duration.ofHours(1);

    private final SecretKey signingKey;
    private final Duration expiration;

    public JwtService(
        @Value("${app.jwt-secret}") String jwtSecret,
        @Value("${app.jwt-expiration-ms:3600000}") long jwtExpirationMs
    ) {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expiration = jwtExpirationMs > 0 ? Duration.ofMillis(jwtExpirationMs) : DEFAULT_EXPIRATION;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiry = now.plus(expiration);

        return Jwts.builder()
            .subject(user.getId().toString())
            .claim("email", user.getEmail())
            .claim("name", user.getName())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(signingKey)
            .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    // currently only check for EXPIRY date
    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            Date exp = claims.getExpiration();
            return exp != null && exp.after(new Date());
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public Duration getExpiration() {
        return expiration;
    }

    public ResponseCookie buildAccessTokenCookie(String jwt) {
        return buildCookie(jwt, expiration);
    }

    public ResponseCookie buildClearAccessTokenCookie() {
        return buildCookie("", Duration.ZERO);
    }

    private static ResponseCookie buildCookie(String value, Duration maxAge) {
        return ResponseCookie.from(ACCESS_TOKEN_COOKIE_NAME, value)
            .httpOnly(true)
            .secure(true)
            .sameSite("Lax")
            .path("/")
            .maxAge(maxAge)
            .build();
    }
}
