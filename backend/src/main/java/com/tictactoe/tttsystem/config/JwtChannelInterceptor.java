package com.tictactoe.tttsystem.config;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class JwtChannelInterceptor implements ChannelInterceptor {

    private final JwtAuthenticationSupport jwtAuthenticationSupport;

    public JwtChannelInterceptor(JwtAuthenticationSupport jwtAuthenticationSupport) {
        this.jwtAuthenticationSupport = jwtAuthenticationSupport;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String token = resolveToken(accessor)
                .orElseThrow(() -> new AccessDeniedException("Missing JWT for WebSocket connection"));

            UsernamePasswordAuthenticationToken authentication = jwtAuthenticationSupport
                .authenticateToken(token)
                .orElseThrow(() -> new AccessDeniedException("Invalid or expired JWT for WebSocket connection"));

            accessor.setUser(authentication);
        } else if (
            (StompCommand.SEND.equals(accessor.getCommand()) || StompCommand.SUBSCRIBE.equals(accessor.getCommand()))
                && accessor.getUser() == null
        ) {
            throw new AccessDeniedException("Unauthenticated STOMP session");
        }

        return message;
    }

    private Optional<String> resolveToken(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        Optional<String> bearerToken = jwtAuthenticationSupport.extractBearerToken(authHeader);
        if (bearerToken.isPresent()) {
            return bearerToken;
        }

        Map<String, Object> sessionAttributes = accessor.getSessionAttributes();
        if (sessionAttributes != null) {
            Object cookieToken = sessionAttributes.get(JwtHandshakeInterceptor.ACCESS_TOKEN_ATTRIBUTE);
            if (cookieToken instanceof String token && !token.isBlank()) {
                return Optional.of(token);
            }
        }

        return Optional.empty();
    }
}
