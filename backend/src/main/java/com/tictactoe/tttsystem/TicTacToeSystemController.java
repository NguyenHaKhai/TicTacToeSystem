package com.tictactoe.tttsystem;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.tttsystem.core.Board;
import com.tictactoe.tttsystem.core.Board2D;
import com.tictactoe.tttsystem.service.TicTacToeBoardService;
import com.tictactoe.tttsystem.service.TicTacToeGameService;

@RestController
public class TicTacToeSystemController {

    @Autowired
    private TicTacToeGameService gameService;

    @Autowired
    private TicTacToeBoardService boardService;

    // TODO: migrate board since it should not be here?
    static Board board = new Board2D();
    // static Player Khai = new HumanPlayer(1);
    // static Player Bot = new ComputerPlayer(2);


    @GetMapping("/")
    public String Hello(){
        return "Hello World from Spring Boot!";
    }

    // * , produces = "application/json" is OPTIONAL since by default, it returns JSON
    // * format JSON: seek getters -> strip the get, make the remaining lowercase -> key -> value: the return of those getters
    @GetMapping(value = "/board", produces = "application/json")
    public String Board() {
        return board.toMessage(); // change to string, may convert back to int[][] later
   }

    // @PostMapping("/move")
    // public int[][] makeMove(@RequestBody MoveRequest move) {
    //     board.setCell(move.getPosition(), Khai.getId());
    //     // TODO Check if the move is valid (e.g., the cell is empty, it's Khai's turn, etc.) before making the move
    //     int botMove = Bot.makeMove(board);
    //     while(botMove == -1) { //skip to the correct move
    //         botMove = Bot.makeMove(board);
    //     }
    //     board.setCell(Bot.makeMove(board), Bot.getId());
    //     return board.getStatus();
    // }

    @PostMapping("/move")
    public ResponseEntity<ServerMessage> makeMove(@RequestBody MoveRequest move) {
        
        ServerMessage svMess = gameService.updateBoard(move, board);
        board.updateBoard(svMess.boardMess());

        return ResponseEntity.ok(svMess);
    }

    // not good, figure this out later
    @PostMapping("/start")
    public ResponseEntity<ServerMessage> startGame(@RequestBody StartRequest startMessage) {
        
        ServerMessage svMess = gameService.makeBoard(startMessage);

        return ResponseEntity.ok(svMess);
    }

    @GetMapping("/boards")
    public ResponseEntity<List<Board>> getAllNodes() {
        return ResponseEntity.ok(boardService.getAllNodes());
    }

    @GetMapping("/boards/{id}")
    public ResponseEntity<Board> getNodeById(@PathVariable String id) {
        Board board = boardService.getNodeById(id);

        if (board == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(board);
    }

}
