package com.tictactoe.tttsystem.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.tictactoe.tttsystem.playwithhuman.PlayerMoveRequest;
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;
import com.tictactoe.tttsystem.service.TicTacToeMultiplayerService;


@Controller
public class MultiplayerController {

    @Autowired
    private final TicTacToeMultiplayerService multiplayerService;

    // Both players send moves to /app/multiplayer-move/{gameId}
    @MessageMapping("/multiplayer-move/{gameId}")
    // The server broadcasts ONLY to players subscribed to /topic/game-state/{gameId}
    @SendTo("/topic/game-state/{gameId}")
    public ServerMultiplayerMessage processMove(@DestinationVariable String gameId, PlayerMoveRequest move) {
        
        // 1. Fetch your existing game state from your database/memory using gameId
        // 2. Validate the move and update the board
        // 3. Save the new state
        // All of above is done in the multiplayerService
        
        // Return the updated state to broadcast it to the room
        return multiplayerService.updateBoard(move);
    }

}