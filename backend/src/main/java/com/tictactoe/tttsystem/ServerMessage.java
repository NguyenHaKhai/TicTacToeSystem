package com.tictactoe.tttsystem;

public record ServerMessage(String id, GameState state, String boardMess) {
    
}
