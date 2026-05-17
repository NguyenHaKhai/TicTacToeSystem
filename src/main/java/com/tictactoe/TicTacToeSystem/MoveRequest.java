package com.tictactoe.TicTacToeSystem;

public class MoveRequest {
    private int row;
    private int col;
    private int position;
    private int player;

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public void setCol(int col) {
        this.col = col;
    }

    public int getPlayer() {
        return player;
    }

    public void setPlayer(int player) {
        this.player = player;
    }

    public int getPosition() {

        return position;

    }

    public void setPosition(int position) {

        this.position = position;

    }
}
