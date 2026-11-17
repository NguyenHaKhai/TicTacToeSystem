package com.tictactoe.tttsystem.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "users",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_users_google_id", columnNames = "google_id")
    }
)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(name = "google_id")
    private String googleId;

    @Column(name = "password_hash", nullable = true)
    private String passwordHash;

    @Column(nullable = false)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_auth_providers", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false)
    private Set<AuthProvider> authProviders = new HashSet<>();

    public User() {
    }

    public User(String email, String passwordHash, String name, Set<AuthProvider> authProviders) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        if (authProviders != null) {
            this.authProviders = new HashSet<>(authProviders);
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Set<AuthProvider> getAuthProviders() {
        return authProviders;
    }

    public void setAuthProviders(Set<AuthProvider> authProviders) {
        this.authProviders = authProviders != null ? new HashSet<>(authProviders) : new HashSet<>();
    }

    public void addAuthProvider(AuthProvider provider) {
        if (provider != null) {
            this.authProviders.add(provider);
        }
    }

    public boolean hasAuthProvider(AuthProvider provider) {
        return provider != null && this.authProviders.contains(provider);
    }
}
