package com.tictactoe.tttsystem.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;

@Service
public class EmailService {

    private final Resend resend;
    private final String fromEmail;

    @Autowired
    public EmailService(
        @Value("${app.resend.api-key}") String apiKey,
        @Value("${app.resend.from-email}") String fromEmail
    ) {
        this(new Resend(apiKey), fromEmail);
    }

    EmailService(Resend resend, String fromEmail) {
        this.resend = resend;
        this.fromEmail = fromEmail;
    }

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        CreateEmailOptions params = CreateEmailOptions.builder()
            .from("TicTacToe <" + fromEmail + ">")
            .to(toEmail)
            .subject("Reset your Tic-Tac-Toe Password")
            .html(
                "<p>Click the link below to reset your password (expires in 15 minutes):</p>"
                    + "<p><a href=\"" + resetLink + "\">Reset Password</a></p>"
            )
            .build();

        try {
            resend.emails().send(params);
        } catch (ResendException e) {
            throw new RuntimeException("Failed to send password reset email", e);
        }
    }
}
