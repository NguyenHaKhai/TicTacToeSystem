package com.tictactoe.tttsystem.service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.tictactoe.tttsystem.core.Board;
import com.tictactoe.tttsystem.core.Board2D;
import com.tictactoe.tttsystem.core.ComputerPlayer;
import com.tictactoe.tttsystem.core.GameState;
import com.tictactoe.tttsystem.core.HumanPlayer;
import com.tictactoe.tttsystem.core.Player;
import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.persistence.InfoRepository;
import com.tictactoe.tttsystem.playwithcomputer.MoveRequest;
import com.tictactoe.tttsystem.playwithcomputer.ServerMessage;
import com.tictactoe.tttsystem.playwithcomputer.StartRequest;

@Service
public class TicTacToeSinglePlayerService {
    private final InfoRepository infoRepository;

    public TicTacToeSinglePlayerService(InfoRepository infoRepository) {
        this.infoRepository = infoRepository;
    }

    // Handle game logic
    // TODO: check whether the game id already included in the database
    public ServerMessage updateBoard(MoveRequest move){
        Board board = new Board2D();
        board.updateBoard(move.boardMess());

        Player human = new HumanPlayer(
            Constant.HUMAN_ID,
            new ByteArrayInputStream((move.moveText() + "\n").getBytes(StandardCharsets.UTF_8))
        );
        Player computer = new ComputerPlayer(Constant.COMPUTER_ID);

        int humanMove = human.makeMove(board);
        GameState humanMoveState = mapHumanMoveState(humanMove);
        if (humanMoveState != GameState.CONT) {
            return saveAndResponse(move.id(), humanMoveState, board);
        }

        board.setCell(humanMove, human.getId());
        if (board.checkWinner3() == human.getId()) {
            return saveAndResponse(move.id(), GameState.WIN, board);
        }
        if (board.isFull()) {
            return saveAndResponse(move.id(), GameState.DRAW, board);
        }

        int computerMove = computer.makeMove(board);
        while (computerMove == -1) {
            computerMove = computer.makeMove(board); // attempt to find 1 valid move for computer
        }

        board.setCell(computerMove, computer.getId());
        if (board.checkWinner3() == computer.getId()) {
            return saveAndResponse(move.id(), GameState.LOST, board);
        }
        if (board.isFull()) {
            return saveAndResponse(move.id(), GameState.DRAW, board);
        }

        return saveAndResponse(move.id(), GameState.CONT, board);
    }

    // Handle the start of the game without saving it yet.
    public ServerMessage makeBoard(StartRequest startMess){
        Board board = new Board2D();

        if (startMess.start() == Constant.COMPUTER_ID) {
            Player computer = new ComputerPlayer(Constant.COMPUTER_ID);
            int computerMove = computer.makeMove(board);
            while (computerMove == -1) {
                computerMove = computer.makeMove(board);
            }
            board.setCell(computerMove, computer.getId());
        }

        return responseFor(UUID.randomUUID().toString(), GameState.CONT, board);
    }

    private ServerMessage saveAndResponse(String id, GameState state, Board board) {
        GameInfo gameInfo = new GameInfo();
        gameInfo.setId(id);
        gameInfo.setBoardMess(board.toMessage());
        gameInfo.setGamestate(state);
        infoRepository.save(gameInfo);

        return responseFor(id, state, board);
    }

    private ServerMessage responseFor(String id, GameState state, Board board) {
        String boardMessage = board.toMessage();
        return new ServerMessage(id, state, boardMessage);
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
