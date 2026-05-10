package com.tictactoe.TicTacToeSystem;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.TicTacToeSystem.core.Board2D;

@RestController
public class TicTacToeSystemController {
    
    static Board2D board = new Board2D(5,5);

    @GetMapping("/")
    public String Hello(){
        return "Hello World from Spring Boot!";
    }

    @GetMapping(value = "/board", produces = "text/plain")
    public String Board() {
        return board.getBoard();
    }
}
