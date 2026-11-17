package com.tictactoe.tttsystem.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.PasswordResetToken;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.PasswordResetTokenRepository;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.EmailService;
import com.tictactoe.tttsystem.service.JwtService;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class AuthController {

    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final String frontendUrl;

    public AuthController(
        UserRepository userRepository,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailService emailService,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.frontendUrl = frontendUrl.endsWith("/")
            ? frontendUrl.substring(0, frontendUrl.length() - 1)
            : frontendUrl;
    }

    public record RegisterRequest(String email, String password, String name) {
    }

    public record LoginRequest(String email, String password) {
    }

    public record ForgotPasswordRequest(String email) {
    }

    public record ResetPasswordRequest(String token, String newPassword) {
    }

    public record AuthResponse(String token, UUID id, String email, String name) {
    }

    public record UserProfileResponse(UUID id, String email, String name, Set<AuthProvider> authProviders) {
    }

    @PostMapping("/register")
    @Transactional
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email and password are required."));
        }

        String email = normalizeEmail(request.email());
        Optional<User> existingOpt = userRepository.findByEmail(email);
        if (existingOpt.isPresent()) {
            String message = existingOpt.get().getPasswordHash() == null
                ? "An account with this email already exists via Google. Please sign in with Google or use \"Forgot Password\" to set a password."
                : "An account with this email already exists.";
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", message));
        }

        String resolvedName = !isBlank(request.name()) ? request.name().trim() : email;
        User user = new User(
            email,
            passwordEncoder.encode(request.password()),
            resolvedName,
            Set.of(AuthProvider.LOCAL)
        );
        User saved = userRepository.save(user);

        return buildAuthSuccessResponse(HttpStatus.CREATED, saved);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email and password are required."));
        }

        String email = normalizeEmail(request.email());
        Optional<User> existingOpt = userRepository.findByEmail(email);
        if (existingOpt.isPresent() && existingOpt.get().getPasswordHash() == null) {
            return ResponseEntity.badRequest().body(Map.of(
                "message",
                "This account uses Google Sign-In and does not have a password yet. Please sign in with Google or click \"Forgot Password\" to set a password for your account.",
                "code",
                "GOOGLE_ACCOUNT_NO_PASSWORD"
            ));
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password())
            );
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid email or password."));
        }

        User user = existingOpt.orElseGet(() -> userRepository.findByEmail(email).orElseThrow());
        return buildAuthSuccessResponse(HttpStatus.OK, user);
    }

    @PostMapping("/forgot-password")
    @Transactional
    public ResponseEntity<Map<String, String>> forgotPassword(@RequestBody ForgotPasswordRequest request) {
        if (request == null || isBlank(request.email())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email is required."));
        }

        String email = normalizeEmail(request.email());
        userRepository.findByEmail(email).ifPresent(user -> {
            passwordResetTokenRepository.deleteByUser(user);

            String token = UUID.randomUUID().toString();
            PasswordResetToken resetToken = new PasswordResetToken(
                token,
                user,
                Instant.now().plus(RESET_TOKEN_TTL)
            );
            passwordResetTokenRepository.save(resetToken);

            String resetLink = frontendUrl + "/reset-password?token=" + token;
            emailService.sendPasswordResetEmail(user.getEmail(), resetLink);
        });

        return ResponseEntity.ok(
            Map.of("message", "If an account with that email exists, a password reset link has been sent.")
        );
    }

    @PostMapping("/reset-password")
    @Transactional
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody ResetPasswordRequest request) {
        if (request == null || isBlank(request.token()) || isBlank(request.newPassword())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Token and new password are required."));
        }

        Optional<PasswordResetToken> tokenOpt = passwordResetTokenRepository.findByToken(request.token().trim());
        if (tokenOpt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid or expired password reset token."));
        }

        PasswordResetToken resetToken = tokenOpt.get();
        if (!resetToken.getExpiryDate().isAfter(Instant.now())) {
            passwordResetTokenRepository.delete(resetToken);
            return ResponseEntity.badRequest().body(Map.of("message", "Password reset token has expired."));
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.addAuthProvider(AuthProvider.LOCAL);
        userRepository.save(user);

        passwordResetTokenRepository.delete(resetToken);

        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully."));
    }

    @GetMapping("/me")
    public ResponseEntity<?> currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Unauthorized"));
        }

        return userRepository.findByEmail(authentication.getName())
            .<ResponseEntity<?>>map(user -> ResponseEntity.ok(
                new UserProfileResponse(user.getId(), user.getEmail(), user.getName(), user.getAuthProviders())
            ))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Unauthorized")));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        ResponseCookie cleared = jwtService.buildClearAccessTokenCookie();
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cleared.toString())
            .body(Map.of("message", "Logged out successfully."));
    }

    private ResponseEntity<AuthResponse> buildAuthSuccessResponse(HttpStatus status, User user) {
        String jwt = jwtService.generateToken(user);
        ResponseCookie cookie = jwtService.buildAccessTokenCookie(jwt);

        return ResponseEntity.status(status)
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .body(new AuthResponse(jwt, user.getId(), user.getEmail(), user.getName()));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
