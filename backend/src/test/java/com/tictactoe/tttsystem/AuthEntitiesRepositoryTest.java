package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.PasswordResetToken;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.PasswordResetTokenRepository;
import com.tictactoe.tttsystem.persistence.UserRepository;

@SpringBootTest
@Transactional
class AuthEntitiesRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Test
    void googleOnlyUserCanBeSavedWithoutPasswordHash() {
        User user = new User("google.user@example.com", null, "Google User", Set.of(AuthProvider.GOOGLE));
        User saved = userRepository.saveAndFlush(user);

        assertNotNull(saved.getId());
        assertNull(saved.getPasswordHash());
        assertTrue(saved.hasAuthProvider(AuthProvider.GOOGLE));
        assertFalse(saved.hasAuthProvider(AuthProvider.LOCAL));

        User found = userRepository.findByEmail("google.user@example.com").orElseThrow();
        assertEquals("Google User", found.getName());
        assertEquals(Set.of(AuthProvider.GOOGLE), found.getAuthProviders());
    }

    @Test
    void duplicateEmailViolatesUniqueConstraint() {
        userRepository.saveAndFlush(new User("dup@example.com", "hash1", "User One", Set.of(AuthProvider.LOCAL)));

        User duplicate = new User("dup@example.com", "hash2", "User Two", Set.of(AuthProvider.LOCAL));
        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicate));
    }

    @Test
    void passwordResetTokenPersistsAndTracksExpiry() {
        User user = userRepository.saveAndFlush(
            new User("reset@example.com", "hash", "Reset User", Set.of(AuthProvider.LOCAL))
        );

        Instant futureExpiry = Instant.now().plus(Duration.ofMinutes(20));
        PasswordResetToken token = new PasswordResetToken("reset-token-123", user, futureExpiry);
        PasswordResetToken savedToken = passwordResetTokenRepository.saveAndFlush(token);

        assertNotNull(savedToken.getId());
        assertFalse(savedToken.isExpired());

        PasswordResetToken found = passwordResetTokenRepository.findByToken("reset-token-123").orElseThrow();
        assertEquals(user.getId(), found.getUser().getId());

        PasswordResetToken expiredToken = new PasswordResetToken(
            "expired-token-456",
            user,
            Instant.now().minus(Duration.ofMinutes(1))
        );
        assertTrue(expiredToken.isExpired());
    }

    @Test
    void googleIdLookupAndUniqueConstraintWorkWhileNullsCoexist() {
        User localOne = new User("local1@example.com", "hash1", "Local One", Set.of(AuthProvider.LOCAL));
        User localTwo = new User("local2@example.com", "hash2", "Local Two", Set.of(AuthProvider.LOCAL));
        userRepository.saveAndFlush(localOne);
        userRepository.saveAndFlush(localTwo);

        User googleUser = new User("g1@example.com", null, "Google One", Set.of(AuthProvider.GOOGLE));
        googleUser.setGoogleId("google-sub-123");
        userRepository.saveAndFlush(googleUser);

        User found = userRepository.findByGoogleId("google-sub-123").orElseThrow();
        assertEquals("g1@example.com", found.getEmail());

        User duplicateGoogle = new User("g2@example.com", null, "Google Two", Set.of(AuthProvider.GOOGLE));
        duplicateGoogle.setGoogleId("google-sub-123");
        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicateGoogle));
    }
}
