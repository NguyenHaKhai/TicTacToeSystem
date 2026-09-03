package com.tictactoe.tttsystem.playwithhuman;
import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.core.PlayerTurn;

public record ServerMultiplayerMessage(String id, GameState state, String boardMess, PlayerTurn whoTurn) {
}

// whoTurns: 
// PLAYER1 if player 1 plays, also when the player 1 wins when GameState is WIN? 
// PLAYER2 if player 2 plays, ...

