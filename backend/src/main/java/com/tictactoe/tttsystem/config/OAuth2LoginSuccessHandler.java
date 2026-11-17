package com.tictactoe.tttsystem.config;

import java.io.IOException;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.JwtService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    public static final String ACCESS_TOKEN_COOKIE_NAME = "access_token";

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final String frontendUrl;

    public OAuth2LoginSuccessHandler(
        UserRepository userRepository,
        JwtService jwtService,
        @Value("${app.frontend-url}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.frontendUrl = normalizeBaseUrl(frontendUrl);
    }

    @Override
    public void onAuthenticationSuccess(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) throws IOException {
        if (!(authentication.getPrincipal() instanceof OAuth2User oAuth2User)) {
            redirectToError(request, response, "oauth_missing_claims");
            return;
        }

        String googleId = oAuth2User.getAttribute("sub");
        String rawEmail = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        Object emailVerifiedAttr = oAuth2User.getAttribute("email_verified");

        if (googleId == null || googleId.isBlank() || rawEmail == null || rawEmail.isBlank()) {
            redirectToError(request, response, "oauth_missing_claims");
            return;
        }

        if (!isEmailVerified(emailVerifiedAttr)) {
            redirectToError(request, response, "email_not_verified");
            return;
        }

        String email = rawEmail.trim();
        Optional<User> resolvedUser = resolveOrCreateUser(googleId, email, name);
        if (resolvedUser.isEmpty()) {
            redirectToError(request, response, "account_link_required");
            return;
        }

        String jwt = jwtService.generateToken(resolvedUser.get());

        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE_NAME, jwt)
            .httpOnly(true)
            .secure(true)
            .sameSite("Lax")
            .path("/")
            .maxAge(jwtService.getExpiration())
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, frontendUrl + "/oauth2/redirect");
    }

    private Optional<User> resolveOrCreateUser(String googleId, String email, String name) {
        Optional<User> byGoogleId = userRepository.findByGoogleId(googleId);
        if (byGoogleId.isPresent()) {
            User existing = byGoogleId.get();
            if (!existing.hasAuthProvider(AuthProvider.GOOGLE)) {
                existing.addAuthProvider(AuthProvider.GOOGLE);
                return Optional.of(userRepository.save(existing));
            }
            return Optional.of(existing);
        }

        Optional<User> byEmail = userRepository.findByEmail(email);
        if (byEmail.isPresent()) {
            User existing = byEmail.get();
            // Do not auto-link into password accounts or overwrite a different Google identity.
            if (existing.getPasswordHash() != null || existing.getGoogleId() != null) {
                return Optional.empty();
            }
            existing.setGoogleId(googleId);
            existing.addAuthProvider(AuthProvider.GOOGLE);
            return Optional.of(userRepository.save(existing));
        }

        User newUser = new User();
        newUser.setGoogleId(googleId);
        newUser.setEmail(email);
        newUser.setName((name != null && !name.isBlank()) ? name.trim() : email);
        newUser.addAuthProvider(AuthProvider.GOOGLE);
        return Optional.of(userRepository.save(newUser));
    }

    private void redirectToError(
        HttpServletRequest request,
        HttpServletResponse response,
        String errorCode
    ) throws IOException {
        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, frontendUrl + "/login?error=" + errorCode);
    }

    private static boolean isEmailVerified(Object emailVerifiedAttr) {
        if (emailVerifiedAttr instanceof Boolean verified) {
            return verified;
        }
        if (emailVerifiedAttr instanceof String verifiedStr) {
            return Boolean.parseBoolean(verifiedStr);
        }
        return false;
    }

    private static String normalizeBaseUrl(String url) {
        if (url != null && url.endsWith("/")) {
            return url.substring(0, url.length() - 1);
        }
        return url;
    }
}
