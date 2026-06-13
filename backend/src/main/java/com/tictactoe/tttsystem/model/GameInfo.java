package com.tictactoe.tttsystem.model;

import com.tictactoe.tttsystem.GameState;

@Entity
@Table(name = "gameinfo")
public class GameInfo {
    
    @Id
    private String id;
    private String boardMess;
    private GameState gamestate;
    
    
}
