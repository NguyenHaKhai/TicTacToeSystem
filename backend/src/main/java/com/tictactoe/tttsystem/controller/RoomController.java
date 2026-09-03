package com.tictactoe.tttsystem.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.tttsystem.playwithhuman.RoomCreateRequest;
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;
import com.tictactoe.tttsystem.service.TicTacToeMultiplayerService;

// Phase 1 for multiplayer: create room by REST api
@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class RoomController {
    @Autowired
    private TicTacToeMultiplayerService gameService; // Handles database logic
    
    @PostMapping("/create-room")
    public ResponseEntity<ServerMultiplayerMessage> createGame(@RequestBody RoomCreateRequest createRoomMessage) {
        
        ServerMultiplayerMessage svMess = gameService.createRoom(createRoomMessage);

        return ResponseEntity.ok(svMess);
    }

    @PostMapping("/join/{gameId}")
    public ResponseEntity<ServerMultiplayerMessage> joinRoom(@PathVariable String gameId) {
        // 1. Look up the gameId in the DB
        // 2. If it exists and has space, change status to "CONT"
        ServerMultiplayerMessage joinedRoom = gameService.addPlayerToGame(gameId);
        
        return ResponseEntity.ok(joinedRoom);
    }
}
