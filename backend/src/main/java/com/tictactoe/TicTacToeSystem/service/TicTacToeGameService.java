package com.tictactoe.TicTacToeSystem.service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;

import com.tictactoe.TicTacToeSystem.GameState;
import com.tictactoe.TicTacToeSystem.MoveRequest;
import com.tictactoe.TicTacToeSystem.ServerMessage;
import com.tictactoe.TicTacToeSystem.StartRequest;
import com.tictactoe.TicTacToeSystem.core.Board;
import com.tictactoe.TicTacToeSystem.core.ComputerPlayer;
import com.tictactoe.TicTacToeSystem.core.HumanPlayer;
import com.tictactoe.TicTacToeSystem.core.Player;

@Service
public class TicTacToeGameService {
    // Handle game logic
    public ServerMessage updateBoard(MoveRequest move, Board board){

        Player human = new HumanPlayer(
            Constant.HUMAN_ID,
            new ByteArrayInputStream((move.moveText() + "\n").getBytes(StandardCharsets.UTF_8))
        );
        Player computer = new ComputerPlayer(Constant.COMPUTER_ID);

        int humanMove = human.makeMove(board);
        GameState humanMoveState = mapHumanMoveState(humanMove);
        if (humanMoveState != GameState.CONT) {
            return responseFor(humanMoveState, board);
        }

        board.setCell(humanMove, human.getId());
        if (board.checkWinner3() == human.getId()) {
            return responseFor(GameState.WIN, board);
        }
        if (board.isFull()) {
            return responseFor(GameState.DRAW, board);
        }

        int computerMove = computer.makeMove(board);
        while (computerMove == -1) {
            computerMove = computer.makeMove(board); // attempt to find 1 valid move for computer
        }

        board.setCell(computerMove, computer.getId());
        if (board.checkWinner3() == computer.getId()) {
            return responseFor(GameState.LOST, board);
        }
        if (board.isFull()) {
            return responseFor(GameState.DRAW, board);
        }

        return responseFor(GameState.CONT, board);
    }

    // Handle the start of the game: although this is not correct since user can just send any board
    public ServerMessage makeBoard(StartRequest startMess){
        return null;
    }

    private ServerMessage responseFor(GameState state, Board board) {
        String boardMessage = board.toMessage();
        return new ServerMessage(state, boardMessage);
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
