package com.tictactoe.tttsystem.service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tictactoe.tttsystem.core.Board;
import com.tictactoe.tttsystem.core.Board2D;
import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.core.HumanPlayer;
import com.tictactoe.tttsystem.core.Player;
import com.tictactoe.tttsystem.core.PlayerTurn;
import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.persistence.InfoRepository;
import com.tictactoe.tttsystem.playwithhuman.PlayerMoveRequest;
import com.tictactoe.tttsystem.playwithhuman.RoomCreateRequest; // reuse it instead of creating RoomCreateResponse which is basically the same?
import com.tictactoe.tttsystem.playwithhuman.ServerMultiplayerMessage;

@Service
public class TicTacToeMultiplayerService {
    private final InfoRepository infoRepository;

    public TicTacToeMultiplayerService(InfoRepository infoRepository) {
        this.infoRepository = infoRepository;
    }

    // Handle room creation and save it in the database: consider a way to erase it later to avoid filling up all the space
    // TODO: consider adding whoTurns to GameInfo or create hash or anything
    public ServerMultiplayerMessage createRoom(RoomCreateRequest createRoomMess){
        Board board = new Board2D();

        GameInfo gameInfo = new GameInfo();
        String id = UUID.randomUUID().toString();
        gameInfo.setId(id);
        gameInfo.setBoardMess(board.toMessage());
        gameInfo.setGamestate(GameState.WAITING);
        infoRepository.save(gameInfo);

        return new ServerMultiplayerMessage(id, GameState.WAITING, board.toMessage(), createRoomMess.whoFirst());
    }

    // Handle room joining: simply check the DB and if exists with the status WAITING -> sent back CONT and join the game, otherwise INVALID is sent
    @Transactional // for lock management and dirty checking
    public ServerMultiplayerMessage addPlayerToGame(String gameId) {
        
        Optional<GameInfo> infoOptional = infoRepository.findByIdWithLock(gameId);

        if (infoOptional.isEmpty()) {
            return new ServerMultiplayerMessage("none", GameState.INVALID, "0", PlayerTurn.NA);
        }

        GameInfo gameInfo = infoOptional.get();

        // check to prevent more than 1 person to join the game
        if (gameInfo.getGamestate() != GameState.WAITING) { 
            return new ServerMultiplayerMessage(gameInfo.getId(), GameState.INVALID, "Game already started and the room is full!", PlayerTurn.NA);
        }

        // Update state: no need to call save() since we already have Transactional that helps with db commit
        gameInfo.setGamestate(GameState.CONT);
        
        // TODO: this one is not fully handle since the gameInfo doesnt contain whoTurns
        // Here we are assuming PLAYER1 always plays first
        return new ServerMultiplayerMessage(gameInfo.getId(), gameInfo.getGamestate(), gameInfo.getBoardMess(), PlayerTurn.PLAYER1);
    }

    // Handle game logic: this should:
    // 1. check the validity of the move and update accordingly
    // 2. consider checking the data in the db first for security reasons
    // RULE: the game-creating person is gonna be 1, while the joining one is 2
    @Transactional
    public ServerMultiplayerMessage updateBoard(PlayerMoveRequest move){

        Optional<GameInfo> infoOptional = infoRepository.findByIdWithLock(move.id());

        if (infoOptional.isEmpty()) {
            return new ServerMultiplayerMessage("none", GameState.INVALID, "No game found", PlayerTurn.NA);
        }

        GameInfo gameInfo = infoOptional.get();

        Board board = new Board2D();
        board.updateBoard(move.boardMess());

        int turn = move.whoPlayed() == PlayerTurn.PLAYER1 ? 1 : (move.whoPlayed() == PlayerTurn.PLAYER2 ? 2 : -1);

        Player human = new HumanPlayer(
            turn,
            new ByteArrayInputStream((move.moveText() + "\n").getBytes(StandardCharsets.UTF_8))
        );

        int humanMove = human.makeMove(board);
        GameState humanMoveState = mapHumanMoveState(humanMove);
        if (humanMoveState != GameState.CONT) {
            gameInfo.setGamestate(humanMoveState);
            return new ServerMultiplayerMessage(move.id(), humanMoveState, board.toMessage(), move.whoPlayed()); // keep the current player's turn
        }

        board.setCell(humanMove, human.getId());
        if (board.checkWinner3() == human.getId()) {
            gameInfo.setGamestate(GameState.WIN);
            return new ServerMultiplayerMessage(move.id(), GameState.WIN, board.toMessage(), move.whoPlayed()); // keep the player's turn to indicate the winner
        }
        if (board.isFull()) {
            gameInfo.setGamestate(GameState.DRAW);
            return new ServerMultiplayerMessage(move.id(), GameState.DRAW, board.toMessage(), move.whoPlayed()); // PlayerTurn here doesnt matter, just signaling the last move
        }

        PlayerTurn switchTurn = turn == 1 ? PlayerTurn.PLAYER2 : (turn == 2 ? PlayerTurn.PLAYER2 : PlayerTurn.NA);
        if(switchTurn != PlayerTurn.NA) return new ServerMultiplayerMessage(move.id(), GameState.CONT, board.toMessage(), switchTurn);
        
        gameInfo.setGamestate(GameState.INVALID);
        return new ServerMultiplayerMessage(move.id(), GameState.INVALID, "Invalid turn detected", switchTurn);
    }

    private GameState mapHumanMoveState(int move) {
        return switch (move) {
            case -3 -> GameState.END;
            case -2 -> GameState.OCCUPIED;
            case -1 -> GameState.INVALID;
            default -> GameState.CONT;
        };
    }

}
