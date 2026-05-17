package com.tictactoe.TicTacToeSystem;

public record JoinGameResponse(
        String gameId,
        int player,
        String symbol,
        GameStateResponse game) {
}
