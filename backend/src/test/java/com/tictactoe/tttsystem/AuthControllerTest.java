package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.PasswordResetToken;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.PasswordResetTokenRepository;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.EmailService;
import com.tictactoe.tttsystem.service.JwtService;

@SpringBootTest
@Transactional
class AuthControllerTest {

    @TestConfiguration
    static class StubEmailConfig {
        @Bean
        @Primary
        CaptureEmailService captureEmailService() {
            return new CaptureEmailService();
        }
    }

    static class CaptureEmailService extends EmailService {
        final List<String> resetLinks = new ArrayList<>();

        CaptureEmailService() {
            super("test-api-key", "onboarding@resend.dev");
        }

        @Override
        public void sendPasswordResetEmail(String toEmail, String resetLink) {
            resetLinks.add(resetLink);
        }
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private CaptureEmailService captureEmailService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        captureEmailService.resetLinks.clear();
    }

    @Test
    void registerCreatesUserHashesPasswordAndReturnsJwtAndCookie() throws Exception {
        MvcResult result = mockMvc.perform(
                post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"Alice@Example.com\",\"password\":\"s3cretPass!\",\"name\":\"Alice\"}")
            )
            .andExpect(status().isCreated())
            .andExpect(header().exists(HttpHeaders.SET_COOKIE))
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.email").value("alice@example.com"))
            .andExpect(jsonPath("$.name").value("Alice"))
            .andReturn();

        User saved = userRepository.findByEmail("alice@example.com").orElseThrow();
        assertNotEquals("s3cretPass!", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("s3cretPass!", saved.getPasswordHash()));
        assertTrue(saved.hasAuthProvider(AuthProvider.LOCAL));

        JsonNode body = OBJECT_MAPPER.readTree(result.getResponse().getContentAsString());
        String jwt = body.get("token").asText();
        assertTrue(jwtService.isTokenValid(jwt));
        assertEquals(saved.getId(), jwtService.extractUserId(jwt));

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("access_token=" + jwt));
        assertTrue(setCookie.contains("HttpOnly"));
    }

    @Test
    void registerRejectsDuplicateEmail() throws Exception {
        userRepository.saveAndFlush(
            new User("dup@example.com", passwordEncoder.encode("pass123"), "Dup User", Set.of(AuthProvider.LOCAL))
        );

        mockMvc.perform(
                post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"dup@example.com\",\"password\":\"otherPass\",\"name\":\"Other\"}")
            )
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void loginAuthenticatesValidCredentials() throws Exception {
        User user = userRepository.saveAndFlush(
            new User("bob@example.com", passwordEncoder.encode("mySecret99"), "Bob", Set.of(AuthProvider.LOCAL))
        );

        MvcResult result = mockMvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"BOB@example.com\",\"password\":\"mySecret99\"}")
            )
            .andExpect(status().isOk())
            .andExpect(header().exists(HttpHeaders.SET_COOKIE))
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.email").value("bob@example.com"))
            .andReturn();

        JsonNode body = OBJECT_MAPPER.readTree(result.getResponse().getContentAsString());
        assertEquals(user.getId(), jwtService.extractUserId(body.get("token").asText()));
    }

    @Test
    void loginRejectsWrongPasswordWithUnauthorized() throws Exception {
        userRepository.saveAndFlush(
            new User("bob2@example.com", passwordEncoder.encode("correctPass"), "Bob Two", Set.of(AuthProvider.LOCAL))
        );

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"bob2@example.com\",\"password\":\"wrongPass\"}")
            )
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginWithGoogleOnlyUserPromptsGoogleOrForgotPassword() throws Exception {
        User googleUser = new User("guser@example.com", null, "Google User", Set.of(AuthProvider.GOOGLE));
        googleUser.setGoogleId("sub-google-1");
        userRepository.saveAndFlush(googleUser);

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"guser@example.com\",\"password\":\"anything\"}")
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("GOOGLE_ACCOUNT_NO_PASSWORD"))
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Google")))
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Forgot Password")));
    }

    @Test
    void resetPasswordUpdatesHashDeletesTokenAndAllowsLogin() throws Exception {
        User googleUser = new User("gsetpass@example.com", null, "G User", Set.of(AuthProvider.GOOGLE));
        googleUser.setGoogleId("sub-google-2");
        userRepository.saveAndFlush(googleUser);

        mockMvc.perform(
                post("/api/auth/forgot-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"gsetpass@example.com\"}")
            )
            .andExpect(status().isOk());

        assertEquals(1, captureEmailService.resetLinks.size());
        String link = captureEmailService.resetLinks.get(0);
        String token = link.substring(link.indexOf("token=") + "token=".length());

        mockMvc.perform(
                post("/api/auth/reset-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"token\":\"" + token + "\",\"newPassword\":\"newPass123!\"}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());

        assertTrue(passwordResetTokenRepository.findByToken(token).isEmpty());

        User updated = userRepository.findByEmail("gsetpass@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("newPass123!", updated.getPasswordHash()));
        assertTrue(updated.hasAuthProvider(AuthProvider.LOCAL));
        assertTrue(updated.hasAuthProvider(AuthProvider.GOOGLE));

        // Token cannot be reused
        mockMvc.perform(
                post("/api/auth/reset-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"token\":\"" + token + "\",\"newPassword\":\"anotherPass\"}")
            )
            .andExpect(status().isBadRequest());

        // User can now log in with the newly set password
        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"gsetpass@example.com\",\"password\":\"newPass123!\"}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void resetPasswordRejectsExpiredToken() throws Exception {
        User user = userRepository.saveAndFlush(
            new User("exp@example.com", passwordEncoder.encode("oldPass"), "Expired", Set.of(AuthProvider.LOCAL))
        );
        passwordResetTokenRepository.saveAndFlush(
            new PasswordResetToken("expired-tok-1", user, Instant.now().minus(Duration.ofMinutes(1)))
        );

        mockMvc.perform(
                post("/api/auth/reset-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"token\":\"expired-tok-1\",\"newPassword\":\"newPass123\"}")
            )
            .andExpect(status().isBadRequest());

        User reloaded = userRepository.findByEmail("exp@example.com").orElseThrow();
        assertTrue(passwordEncoder.matches("oldPass", reloaded.getPasswordHash()));
        assertFalse(passwordEncoder.matches("newPass123", reloaded.getPasswordHash()));
    }
}
