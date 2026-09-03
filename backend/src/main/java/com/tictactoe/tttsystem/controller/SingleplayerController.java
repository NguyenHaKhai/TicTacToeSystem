package com.tictactoe.tttsystem.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.playwithcomputer.MoveRequest;
import com.tictactoe.tttsystem.playwithcomputer.ServerMessage;
import com.tictactoe.tttsystem.playwithcomputer.StartRequest;
import com.tictactoe.tttsystem.service.TicTacToeSinglePlayerService;
import com.tictactoe.tttsystem.service.TicTacToeInfoService;

@CrossOrigin(origins = "http://localhost:5173", maxAge = 3600)
@RestController
public class SingleplayerController {

    @Autowired
    private TicTacToeSinglePlayerService gameService;

    @Autowired
    private TicTacToeInfoService infoService;

    @GetMapping("/")
    public String Hello(){
        return "Hello World from Spring Boot!";
    }

    // * , produces = "application/json" is OPTIONAL since by default, it returns JSON
    // * format JSON: seek getters -> strip the get, make the remaining lowercase -> key -> value: the return of those getters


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
        
        ServerMessage svMess = gameService.updateBoard(move);

        return ResponseEntity.ok(svMess);
    }

    @PostMapping("/start")
    public ResponseEntity<ServerMessage> startGame(@RequestBody StartRequest startMessage) {
        
        ServerMessage svMess = gameService.makeBoard(startMessage);

        return ResponseEntity.ok(svMess);
    }

    @GetMapping("/boards")
    public ResponseEntity<List<GameInfo>> getAllNodes() {
        return ResponseEntity.ok(infoService.getAllNodes());
    }

    @GetMapping("/boards/{id}")
    public ResponseEntity<GameInfo> getNodeById(@PathVariable String id) {
        GameInfo gameInfo = infoService.getNodeById(id);

        if (gameInfo == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(gameInfo);
    }

}
