package com.tictactoe.tttsystem.model;

import com.tictactoe.tttsystem.core.GameState;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "gameinfo")
public class GameInfo {
    
    @Id
    private String id;
    private String boardMess; // get from board.toMessage()
    private GameState gamestate;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBoardMess() {
        return boardMess;
    }

    public void setBoardMess(String boardMess) {
        this.boardMess = boardMess;
    }

    public GameState getGamestate() {
        return gamestate;
    }

    public void setGamestate(GameState gamestate) {
        this.gamestate = gamestate;
    }
    
    
}
