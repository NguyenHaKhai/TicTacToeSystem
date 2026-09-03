package com.tictactoe.tttsystem.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

import com.tictactoe.tttsystem.core.Board;
import com.tictactoe.tttsystem.core.Board2D;
import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.persistence.InfoRepository;
import com.tictactoe.tttsystem.playwithcomputer.ServerMessage; // reuse it instead of creating RoomCreateResponse which is basically the same?
import com.tictactoe.tttsystem.playwithhuman.RoomCreateRequest;

@Service
public class TicTacToeMultiplayerService {
    private final InfoRepository infoRepository;

    public TicTacToeMultiplayerService(InfoRepository infoRepository) {
        this.infoRepository = infoRepository;
    }

    // Handle room creation and save it in the database: .
    public ServerMessage createRoom(RoomCreateRequest createRoomMess){
        Board board = new Board2D();

        GameInfo gameInfo = new GameInfo();
        String id = UUID.randomUUID().toString();
        gameInfo.setId(id);
        gameInfo.setBoardMess(board.toMessage());
        gameInfo.setGamestate(GameState.WAITING);
        infoRepository.save(gameInfo);

        return new ServerMessage(id, GameState.WAITING, board.toMessage());
    }

    // Handle room joining: simply check the DB and if exists with the status WAITING -> sent back CONT and join the game, otherwise INVALID is sent
    @Transactional // for lock management and dirty checking
    public ServerMessage addPlayerToGame(String gameId) {
        
        Optional<GameInfo> infoOptional = infoRepository.findByIdWithLock(gameId);

        if (infoOptional.isEmpty()) {
            return new ServerMessage("none", GameState.INVALID, "0");
        }

        GameInfo gameInfo = infoOptional.get();

        // check to prevent more than 1 person to join the game
        if (gameInfo.getGamestate() != GameState.WAITING) { 
            return new ServerMessage(gameInfo.getId(), GameState.INVALID, "Game đã đầy hoặc đã bắt đầu!");
        }

        // Update state: no need to call save() since we already have Transactional that helps with db commit
        gameInfo.setGamestate(GameState.CONT);
        
        return new ServerMessage(gameInfo.getId(), gameInfo.getGamestate(), gameInfo.getBoardMess());
    }

}
