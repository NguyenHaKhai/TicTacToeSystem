package com.tictactoe.tttsystem.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.tictactoe.tttsystem.core.GameState;
// import com.tictactoe.tttsystem.playwithcomputer.ServerMessage;
import com.tictactoe.tttsystem.playwithhuman.StartRequest;

@Controller
public class MultiplayerController {

    // Both players send moves to /app/multiplayer-move/{gameId}
    @MessageMapping("/multiplayer-move/{gameId}")
    // The server broadcasts ONLY to players subscribed to /topic/game-state/{gameId}
    @SendTo("/topic/game-state/{gameId}")
    public GameState processMove(@DestinationVariable String gameId, GameMove move) {
        
        // 1. Fetch your existing game state from your database/memory using gameId
        // 2. Validate the move and update the board
        // 3. Save the new state
        
        // Return the updated state to broadcast it to the room
        return new GameState(updatedBoard, nextTurn, winner); 
    }

}