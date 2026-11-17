package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.transaction.annotation.Transactional;

import com.tictactoe.tttsystem.config.OAuth2LoginSuccessHandler;
import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.JwtService;

@SpringBootTest
@Transactional
class OAuth2LoginSuccessHandlerTest {

    @Autowired
    private OAuth2LoginSuccessHandler successHandler;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void newGoogleUserIsCreatedAndGetsHttpOnlyJwtCookie() throws Exception {
        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-new-1",
            "email", "new.google@example.com",
            "name", "New Google User",
            "email_verified", true
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/oauth2/redirect", response.getRedirectedUrl());

        String setCookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(setCookie);
        assertTrue(setCookie.startsWith("access_token="));
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("Secure"));
        assertTrue(setCookie.contains("SameSite=Lax"));
        assertTrue(setCookie.contains("Path=/"));
        assertTrue(setCookie.contains("Max-Age=3600"));

        String jwt = extractCookieValue(setCookie, "access_token");
        assertTrue(jwtService.isTokenValid(jwt));

        User saved = userRepository.findByGoogleId("google-sub-new-1").orElseThrow();
        assertEquals("new.google@example.com", saved.getEmail());
        assertEquals("New Google User", saved.getName());
        assertNull(saved.getPasswordHash());
        assertTrue(saved.hasAuthProvider(AuthProvider.GOOGLE));
        assertEquals(saved.getId(), jwtService.extractUserId(jwt));
    }

    @Test
    void existingGoogleUserLogsInIdempotently() throws Exception {
        User existing = new User("existing.g@example.com", null, "Existing Google", Set.of(AuthProvider.GOOGLE));
        existing.setGoogleId("google-sub-existing");
        existing = userRepository.saveAndFlush(existing);

        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-existing",
            "email", "existing.g@example.com",
            "name", "Existing Google",
            "email_verified", true
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/oauth2/redirect", response.getRedirectedUrl());
        assertEquals(1, userRepository.count());

        String jwt = extractCookieValue(response.getHeader(HttpHeaders.SET_COOKIE), "access_token");
        assertEquals(existing.getId(), jwtService.extractUserId(jwt));
    }

    @Test
    void unverifiedEmailRedirectsWithoutCookieOrUserCreation() throws Exception {
        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-unverified",
            "email", "unverified@example.com",
            "name", "Unverified",
            "email_verified", false
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/login?error=email_not_verified", response.getRedirectedUrl());
        assertNull(response.getHeader(HttpHeaders.SET_COOKIE));
        assertFalse(userRepository.existsByEmail("unverified@example.com"));
    }

    @Test
    void nullEmailVerifiedClaimRedirectsWithoutCookieOrUserCreation() throws Exception {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("sub", "google-sub-null-verified");
        attrs.put("email", "nullverified@example.com");
        attrs.put("name", "Null Verified");

        OAuth2AuthenticationToken auth = buildOAuth2Auth(attrs);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/login?error=email_not_verified", response.getRedirectedUrl());
        assertNull(response.getHeader(HttpHeaders.SET_COOKIE));
        assertFalse(userRepository.existsByEmail("nullverified@example.com"));
    }

    @Test
    void missingClaimsRedirectsToError() throws Exception {
        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-no-email",
            "email_verified", true
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/login?error=oauth_missing_claims", response.getRedirectedUrl());
        assertNull(response.getHeader(HttpHeaders.SET_COOKIE));
    }

    @Test
    void existingPasswordUserIsNotAutoLinked() throws Exception {
        User passwordUser = new User("local@example.com", "$2a$10$hashed", "Local User", Set.of(AuthProvider.LOCAL));
        userRepository.saveAndFlush(passwordUser);

        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-collision",
            "email", "local@example.com",
            "name", "Local User",
            "email_verified", true
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/login?error=account_link_required", response.getRedirectedUrl());
        assertNull(response.getHeader(HttpHeaders.SET_COOKIE));

        User reloaded = userRepository.findByEmail("local@example.com").orElseThrow();
        assertNull(reloaded.getGoogleId());
        assertFalse(reloaded.hasAuthProvider(AuthProvider.GOOGLE));
    }

    @Test
    void existingUserWithDifferentGoogleIdIsNotOverwritten() throws Exception {
        User otherGoogle = new User("shared@example.com", null, "Other Google", Set.of(AuthProvider.GOOGLE));
        otherGoogle.setGoogleId("google-sub-original");
        userRepository.saveAndFlush(otherGoogle);

        OAuth2AuthenticationToken auth = buildOAuth2Auth(Map.of(
            "sub", "google-sub-different",
            "email", "shared@example.com",
            "name", "Different Google",
            "email_verified", true
        ));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        successHandler.onAuthenticationSuccess(request, response, auth);

        assertEquals("http://localhost:5173/login?error=account_link_required", response.getRedirectedUrl());
        assertNull(response.getHeader(HttpHeaders.SET_COOKIE));

        User reloaded = userRepository.findByEmail("shared@example.com").orElseThrow();
        assertEquals("google-sub-original", reloaded.getGoogleId());
    }

    private static OAuth2AuthenticationToken buildOAuth2Auth(Map<String, Object> attributes) {
        String nameAttrKey = attributes.containsKey("sub") ? "sub" : "email_verified";
        OAuth2User oAuth2User = new DefaultOAuth2User(
            List.of(new SimpleGrantedAuthority("ROLE_USER")),
            attributes,
            nameAttrKey
        );
        return new OAuth2AuthenticationToken(oAuth2User, oAuth2User.getAuthorities(), "google");
    }

    private static String extractCookieValue(String setCookieHeader, String cookieName) {
        assertNotNull(setCookieHeader);
        String prefix = cookieName + "=";
        int start = setCookieHeader.indexOf(prefix);
        assertTrue(start >= 0);
        int valueStart = start + prefix.length();
        int end = setCookieHeader.indexOf(';', valueStart);
        return end >= 0 ? setCookieHeader.substring(valueStart, end) : setCookieHeader.substring(valueStart);
    }
}
