package com.tictactoe.tttsystem.playwithcomputer;
import com.tictactoe.tttsystem.core.GameState;

public record ServerMessage(String id, GameState state, String boardMess) {
    
}
