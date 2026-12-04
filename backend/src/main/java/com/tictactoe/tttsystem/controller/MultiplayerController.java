package com.tictactoe.tttsystem.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.core.PlayerTurn;
import com.tictactoe.tttsystem.playwithhuman.PlayerMoveRequest;
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;
import com.tictactoe.tttsystem.service.TicTacToeMultiplayerService;


@Controller
public class MultiplayerController {

    private final TicTacToeMultiplayerService multiplayerService;
    private final SimpMessagingTemplate messagingTemplate;

    public MultiplayerController(
        TicTacToeMultiplayerService multiplayerService,
        SimpMessagingTemplate messagingTemplate
    ) {
        this.multiplayerService = multiplayerService;
        this.messagingTemplate = messagingTemplate;
    }

    // Both players send moves to /app/multiplayer-move/{gameId}
    @MessageMapping("/multiplayer-move/{gameId}")
    public void processMove(
        @DestinationVariable String gameId,
        PlayerMoveRequest move,
        @Header(name = "simpSessionId", required = false) String sessionId
    ) {
        ServerMultiplayerMessage result = multiplayerService.updateBoard(gameId, move);

        // Only broadcast valid game-state transitions to everyone in the room
        if (isValidBroadcastState(result)) {
            messagingTemplate.convertAndSend("/topic/game-state/" + gameId, result);
            return;
        }

        // Send move/room errors back only to the originating WebSocket session
        // No need to send to opponent, otherwise it creates a bug that make both unable to continue the game
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        headerAccessor.setSessionId(sessionId);
        headerAccessor.setLeaveMutable(true);
        messagingTemplate.convertAndSendToUser(
            sessionId,
            "/queue/errors",
            result,
            headerAccessor.getMessageHeaders()
        );
    }

    // valid states are CONT, DRAW, WIN
    private static boolean isValidBroadcastState(ServerMultiplayerMessage result) {
        GameState state = result.state();
        return (state == GameState.CONT || state == GameState.WIN || state == GameState.DRAW)
            && result.whoTurn() != PlayerTurn.NA;
    }

}