package com.tictactoe.tttsystem.core;

public enum GameState {
    INVALID,
    OCCUPIED,
    END,
    CONT,
    WIN,
    LOST,
    DRAW,
    WAITING, // for multiplayer mode
}
