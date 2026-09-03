package com.tictactoe.tttsystem.playwithhuman;

import com.tictactoe.tttsystem.core.PlayerTurn;

public record PlayerMoveRequest(String id, String boardMess, int moveText, PlayerTurn whoPlayed) {
    
}
// GameState whoPlayed is either PLAYER1 and PLAYER2
