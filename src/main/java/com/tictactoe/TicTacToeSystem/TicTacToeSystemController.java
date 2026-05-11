package com.tictactoe.TicTacToeSystem;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.TicTacToeSystem.core.Board2D;
import com.tictactoe.TicTacToeSystem.core.ComputerPlayer;
import com.tictactoe.TicTacToeSystem.core.HumanPlayer;
import com.tictactoe.TicTacToeSystem.core.Player;



@RestController
public class TicTacToeSystemController {
    
    static Board2D board = new Board2D(5,5);
    static Player Khai = new HumanPlayer(1);
    static Player Bot = new ComputerPlayer(2);


    @GetMapping("/")
    public String Hello(){
        return "Hello World from Spring Boot!";
    }

    // * , produces = "application/json" is OPTIONAL since by default, it returns JSON
    // * format JSON: seek getters -> strip the get, make the remaining lowercase -> key -> value: the return of those getters
    @GetMapping(value = "/board", produces = "application/json")
    public Board2D Board() {
        return board;
    }

    @GetMapping(value = "/human", produces = "application/json")
    public Player HumanPLayer() {
        return Khai;
    }

    @GetMapping(value = "/bot", produces = "application/json")
    public Player ComputerPLayer() {
        return Bot;
    }

    @PostMapping("move")
    public Board2D makeMove(@RequestBody MoveRequest move) {
        board.setCell(move.getPosition(), Khai.getId());
        return board;
    }
}
