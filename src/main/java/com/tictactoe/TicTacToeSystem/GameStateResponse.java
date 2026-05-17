package com.tictactoe.TicTacToeSystem;

public record GameStateResponse(
        String gameId,
        int[][] board,
        int currentPlayer,
        int winner,
        boolean draw,
        boolean finished,
        boolean playerTwoJoined,
        String message) {
}
