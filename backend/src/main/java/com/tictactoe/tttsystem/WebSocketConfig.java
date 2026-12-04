package com.tictactoe.tttsystem;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.tictactoe.tttsystem.config.JwtChannelInterceptor;
import com.tictactoe.tttsystem.config.JwtHandshakeInterceptor;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtHandshakeInterceptor jwtHandshakeInterceptor;
    private final JwtChannelInterceptor jwtChannelInterceptor;

    public WebSocketConfig(
        JwtHandshakeInterceptor jwtHandshakeInterceptor,
        JwtChannelInterceptor jwtChannelInterceptor
    ) {
        this.jwtHandshakeInterceptor = jwtHandshakeInterceptor;
        this.jwtChannelInterceptor = jwtChannelInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // The endpoint React will use to connect to the server
        registry.addEndpoint("/ws-tictactoe")
            .setAllowedOrigins("http://localhost:5173", "http://localhost:3000")
            .addInterceptors(jwtHandshakeInterceptor)
            .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // Frontend subscribes to channels starting with /topic or /queue
        registry.enableSimpleBroker("/topic", "/queue");
        // Frontend sends messages to endpoints starting with /app
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(jwtChannelInterceptor);
    }
}
