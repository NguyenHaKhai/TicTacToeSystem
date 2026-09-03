package com.tictactoe.tttsystem.playwithhuman;

import com.tictactoe.tttsystem.core.PlayerTurn;

public record RoomCreateRequest(PlayerTurn whoFirst, String format) {
}
