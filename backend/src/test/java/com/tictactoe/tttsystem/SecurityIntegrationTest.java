package com.tictactoe.tttsystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.tictactoe.tttsystem.config.JwtChannelInterceptor;
import com.tictactoe.tttsystem.config.JwtHandshakeInterceptor;
import com.tictactoe.tttsystem.model.AuthProvider;
import com.tictactoe.tttsystem.model.User;
import com.tictactoe.tttsystem.persistence.UserRepository;
import com.tictactoe.tttsystem.service.JwtService;

import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;

@SpringBootTest
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtHandshakeInterceptor jwtHandshakeInterceptor;

    @Autowired
    private JwtChannelInterceptor jwtChannelInterceptor;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .addFilters(springSecurityFilterChain)
            .build();
    }

    @Test
    void unauthenticatedRequestsToProtectedEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/boards"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/create-room").contentType("application/json").content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidJwtReturns401OnProtectedEndpoint() throws Exception {
        mockMvc.perform(
                get("/api/auth/me")
                    .cookie(new Cookie("access_token", "not.a.valid.jwt"))
            )
            .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwtCookieAndBearerHeaderAuthenticateProtectedEndpoints() throws Exception {
        User user = userRepository.saveAndFlush(
            new User("sec@example.com", passwordEncoder.encode("pass123"), "Sec User", Set.of(AuthProvider.LOCAL))
        );
        String jwt = jwtService.generateToken(user);

        mockMvc.perform(get("/api/auth/me").cookie(new Cookie("access_token", jwt)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("sec@example.com"))
            .andExpect(jsonPath("$.name").value("Sec User"));

        mockMvc.perform(get("/boards").header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
            .andExpect(status().isOk());
    }

    @Test
    void sockJsInfoHandshakeAndOAuthAuthorizationArePermitted() throws Exception {
        mockMvc.perform(get("/ws-tictactoe/info"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/oauth2/authorization/google"))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    void corsPreflightAllowsFrontendOriginWithCredentials() throws Exception {
        mockMvc.perform(
                options("/api/auth/me")
                    .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                    .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
            )
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
            .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void logoutClearsAccessTokenCookie() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.containsString("Max-Age=0")));
    }

    @Test
    void stompConnectAcceptsValidBearerTokenAndHandshakeCookieAndRejectsMissingOrInvalid() {
        User user = userRepository.saveAndFlush(
            new User("ws@example.com", passwordEncoder.encode("pass123"), "WS User", Set.of(AuthProvider.LOCAL))
        );
        String jwt = jwtService.generateToken(user);
        MessageChannel dummyChannel = (message, timeout) -> true;

        // 1. Valid Bearer native header
        StompHeaderAccessor bearerAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        bearerAccessor.setLeaveMutable(true);
        bearerAccessor.setNativeHeader(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
        Message<byte[]> bearerConnect = MessageBuilder.createMessage(new byte[0], bearerAccessor.getMessageHeaders());

        jwtChannelInterceptor.preSend(bearerConnect, dummyChannel);
        assertNotNull(bearerAccessor.getUser());
        assertEquals("ws@example.com", bearerAccessor.getUser().getName());

        // 2. Valid HttpOnly cookie copied during handshake
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setCookies(new Cookie("access_token", jwt));
        Map<String, Object> sessionAttrs = new HashMap<>();
        boolean handshakeAllowed = jwtHandshakeInterceptor.beforeHandshake(
            new ServletServerHttpRequest(servletRequest),
            new ServletServerHttpResponse(new MockHttpServletResponse()),
            null,
            sessionAttrs
        );
        assertTrue(handshakeAllowed);
        assertEquals(jwt, sessionAttrs.get(JwtHandshakeInterceptor.ACCESS_TOKEN_ATTRIBUTE));

        StompHeaderAccessor cookieAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        cookieAccessor.setLeaveMutable(true);
        cookieAccessor.setSessionAttributes(sessionAttrs);
        Message<byte[]> cookieConnect = MessageBuilder.createMessage(new byte[0], cookieAccessor.getMessageHeaders());

        jwtChannelInterceptor.preSend(cookieConnect, dummyChannel);
        assertNotNull(cookieAccessor.getUser());
        assertEquals("ws@example.com", cookieAccessor.getUser().getName());

        // 3. Missing token rejected
        StompHeaderAccessor missingAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        missingAccessor.setSessionAttributes(new HashMap<>());
        Message<byte[]> missingConnect = MessageBuilder.createMessage(new byte[0], missingAccessor.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> jwtChannelInterceptor.preSend(missingConnect, dummyChannel));

        // 4. Invalid token rejected
        StompHeaderAccessor invalidAccessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        invalidAccessor.setNativeHeader(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token");
        Message<byte[]> invalidConnect = MessageBuilder.createMessage(new byte[0], invalidAccessor.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> jwtChannelInterceptor.preSend(invalidConnect, dummyChannel));

        // 5. Unauthenticated SEND rejected
        StompHeaderAccessor sendAccessor = StompHeaderAccessor.create(StompCommand.SEND);
        Message<byte[]> unauthSend = MessageBuilder.createMessage(new byte[0], sendAccessor.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> jwtChannelInterceptor.preSend(unauthSend, dummyChannel));
    }
}
