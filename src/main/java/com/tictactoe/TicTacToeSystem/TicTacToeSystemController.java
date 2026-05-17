package com.tictactoe.TicTacToeSystem;

import java.util.Collection;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TicTacToeSystemController {

    private final TicTacToeGameService gameService;

    public TicTacToeSystemController(TicTacToeGameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/")
    public String hello() {
        return "TicTacToe server is running.";
    }

    @PostMapping(value = "/games", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public JoinGameResponse createGame() {
        return gameService.createGame();
    }

    @PostMapping(value = "/games/{gameId}/join", produces = "application/json")
    public JoinGameResponse joinGame(@PathVariable String gameId) {
        return gameService.joinGame(gameId);
    }

    @GetMapping(value = "/games/{gameId}", produces = "application/json")
    public GameStateResponse getGame(@PathVariable String gameId) {
        return gameService.getGame(gameId);
    }

    @PostMapping(value = "/games/{gameId}/move", produces = "application/json")
    public GameStateResponse makeMove(@PathVariable String gameId, @RequestBody MoveRequest move) {
        return gameService.makeMove(gameId, move);
    }

    @GetMapping(value = "/games", produces = "application/json")
    public Collection<GameStateResponse> listGames() {
        return gameService.listGames();
    }
}
