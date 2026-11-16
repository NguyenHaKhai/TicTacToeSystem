package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.PasswordResetTokenRepository;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.EmailService;

@SpringBootTest
@Transactional
class ForgotPasswordEndpointTest {

    @TestConfiguration
    static class StubEmailConfig {
        @Bean
        @Primary
        RecordingEmailService recordingEmailService() {
            return new RecordingEmailService();
        }
    }

    static class RecordingEmailService extends EmailService {
        record SentEmail(String toEmail, String resetLink) {
        }

        final List<SentEmail> sentEmails = new ArrayList<>();

        RecordingEmailService() {
            super("test-api-key", "onboarding@resend.dev");
        }

        @Override
        public void sendPasswordResetEmail(String toEmail, String resetLink) {
            sentEmails.add(new SentEmail(toEmail, resetLink));
        }

        void clear() {
            sentEmails.clear();
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private RecordingEmailService recordingEmailService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        recordingEmailService.clear();
    }

    @Test
    void forgotPasswordSendsResetEmailForExistingUser() throws Exception {
        userRepository.saveAndFlush(
            new User("player@example.com", "hash", "Player One", Set.of(AuthProvider.LOCAL))
        );

        mockMvc.perform(
                post("/api/auth/forgot-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"player@example.com\"}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());

        assertEquals(1, recordingEmailService.sentEmails.size());
        RecordingEmailService.SentEmail sent = recordingEmailService.sentEmails.get(0);
        assertEquals("player@example.com", sent.toEmail());
        assertTrue(sent.resetLink().startsWith("http://localhost:5173/reset-password?token="));

        String token = sent.resetLink().substring("http://localhost:5173/reset-password?token=".length());
        assertTrue(passwordResetTokenRepository.findByToken(token).isPresent());
    }

    @Test
    void forgotPasswordReturnsOkWithoutSendingEmailForUnknownUser() throws Exception {
        mockMvc.perform(
                post("/api/auth/forgot-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"unknown@example.com\"}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").exists());

        assertTrue(recordingEmailService.sentEmails.isEmpty());
    }

    @Test
    void forgotPasswordReturnsBadRequestWhenEmailIsBlank() throws Exception {
        mockMvc.perform(
                post("/api/auth/forgot-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"  \"}")
            )
            .andExpect(status().isBadRequest());

        assertTrue(recordingEmailService.sentEmails.isEmpty());
    }
}
