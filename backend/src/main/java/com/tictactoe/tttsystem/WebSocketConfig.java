package com.tictactoe.tttsystem;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // The endpoint React will use to connect to the server
        registry.addEndpoint("/ws-tictactoe")
            .setAllowedOrigins("http://localhost:5173", "http://localhost:3000")
            .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Frontend subscribes to channels starting with /topic
        registry.enableSimpleBroker("/topic");
        // Frontend sends messages to endpoints starting with /app
        registry.setApplicationDestinationPrefixes("/app");
    }
}