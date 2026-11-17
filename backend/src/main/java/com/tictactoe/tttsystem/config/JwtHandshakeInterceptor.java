package com.tictactoe.tttsystem.config;

import java.util.Map;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ACCESS_TOKEN_ATTRIBUTE = "access_token";

    private final JwtAuthenticationSupport jwtAuthenticationSupport;

    public JwtHandshakeInterceptor(JwtAuthenticationSupport jwtAuthenticationSupport) {
        this.jwtAuthenticationSupport = jwtAuthenticationSupport;
    }

    @Override
    public boolean beforeHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler wsHandler,
        Map<String, Object> attributes
    ) {
        if (request instanceof ServletServerHttpRequest servletRequest) {
            jwtAuthenticationSupport.extractTokenFromRequest(servletRequest.getServletRequest())
                .ifPresent(token -> attributes.put(ACCESS_TOKEN_ATTRIBUTE, token));
        }
        return true;
    }

    @Override
    public void afterHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler wsHandler,
        Exception exception
    ) {
        // No-op
    }
}
