package com.tictactoe.tttsystem.controller;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

import com.tictactoe.tttsystem.playwithhuman.PlayerMoveRequest;
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;
import com.tictactoe.tttsystem.service.TicTacToeMultiplayerService;


@Controller
public class MultiplayerController {

    private final TicTacToeMultiplayerService multiplayerService;

    public MultiplayerController(TicTacToeMultiplayerService multiplayerService) {
        this.multiplayerService = multiplayerService;
    }

    // Both players send moves to /app/multiplayer-move/{gameId}
    @MessageMapping("/multiplayer-move/{gameId}")
    // The server broadcasts ONLY to players subscribed to /topic/game-state/{gameId}
    @SendTo("/topic/game-state/{gameId}")
    public ServerMultiplayerMessage processMove(@DestinationVariable String gameId, PlayerMoveRequest move) {
        
        return multiplayerService.updateBoard(gameId, move);
    }

}