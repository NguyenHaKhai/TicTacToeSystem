package com.tictactoe.TicTacToeSystem;

import java.security.SecureRandom;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicTacToeGameService {

    private static final int BOARD_SIZE = 3;
    private static final String SYMBOLS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final Map<String, GameSession> games = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public JoinGameResponse createGame() {
        String gameId = newGameId();
        GameSession game = new GameSession(gameId);
        games.put(gameId, game);
        return new JoinGameResponse(gameId, 1, "X", toResponse(game));
    }

    public JoinGameResponse joinGame(String gameId) {
        GameSession game = findGame(gameId);
        synchronized (game) {
            if (game.isPlayerTwoJoined()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This game already has two players.");
            }
            game.joinPlayerTwo();
            return new JoinGameResponse(game.getGameId(), 2, "O", toResponse(game));
        }
    }

    public GameStateResponse getGame(String gameId) {
        return toResponse(findGame(gameId));
    }

    public Collection<GameStateResponse> listGames() {
        return games.values().stream().map(this::toResponse).toList();
    }

    public GameStateResponse makeMove(String gameId, MoveRequest move) {
        GameSession game = findGame(gameId);
        synchronized (game) {
            if (!game.isPlayerTwoJoined()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Waiting for player 2 to join.");
            }
            if (game.isFinished()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This game is already finished.");
            }
            if (move.getPlayer() != game.getCurrentPlayer()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "It is not your turn.");
            }
            game.placeMove(move.getRow(), move.getCol(), move.getPlayer());
            return toResponse(game);
        }
    }

    private GameSession findGame(String gameId) {
        GameSession game = games.get(normalizeGameId(gameId));
        if (game == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Game not found.");
        }
        return game;
    }

    private GameStateResponse toResponse(GameSession game) {
        synchronized (game) {
            return new GameStateResponse(
                    game.getGameId(),
                    game.copyBoard(),
                    game.getCurrentPlayer(),
                    game.getWinner(),
                    game.isDraw(),
                    game.isFinished(),
                    game.isPlayerTwoJoined(),
                    game.getMessage());
        }
    }

    private String newGameId() {
        String gameId;
        do {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                builder.append(SYMBOLS.charAt(random.nextInt(SYMBOLS.length())));
            }
            gameId = builder.toString();
        } while (games.containsKey(gameId));
        return gameId;
    }

    private String normalizeGameId(String gameId) {
        return gameId == null ? "" : gameId.trim().toUpperCase();
    }

    private static final class GameSession {
        private final String gameId;
        private final int[][] board = new int[BOARD_SIZE][BOARD_SIZE];
        private int currentPlayer = 1;
        private int winner;
        private boolean draw;
        private boolean playerTwoJoined;
        private String message = "Waiting for player 2 to join.";

        private GameSession(String gameId) {
            this.gameId = gameId;
        }

        private String getGameId() {
            return gameId;
        }

        private int getCurrentPlayer() {
            return currentPlayer;
        }

        private int getWinner() {
            return winner;
        }

        private boolean isDraw() {
            return draw;
        }

        private boolean isFinished() {
            return winner != 0 || draw;
        }

        private boolean isPlayerTwoJoined() {
            return playerTwoJoined;
        }

        private String getMessage() {
            return message;
        }

        private void joinPlayerTwo() {
            playerTwoJoined = true;
            message = "Player X's turn.";
        }

        private void placeMove(int row, int col, int player) {
            validatePosition(row, col);
            if (board[row][col] != 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "That cell is already taken.");
            }

            board[row][col] = player;
            winner = checkWinner();
            draw = winner == 0 && isBoardFull();

            if (winner != 0) {
                message = "Player " + symbolFor(winner) + " wins.";
            } else if (draw) {
                message = "Draw game.";
            } else {
                currentPlayer = currentPlayer == 1 ? 2 : 1;
                message = "Player " + symbolFor(currentPlayer) + "'s turn.";
            }
        }

        private int[][] copyBoard() {
            int[][] copy = new int[BOARD_SIZE][BOARD_SIZE];
            for (int row = 0; row < BOARD_SIZE; row++) {
                System.arraycopy(board[row], 0, copy[row], 0, BOARD_SIZE);
            }
            return copy;
        }

        private void validatePosition(int row, int col) {
            if (row < 0 || row >= BOARD_SIZE || col < 0 || col >= BOARD_SIZE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Move is outside the board.");
            }
        }

        private int checkWinner() {
            for (int i = 0; i < BOARD_SIZE; i++) {
                if (board[i][0] != 0 && board[i][0] == board[i][1] && board[i][1] == board[i][2]) {
                    return board[i][0];
                }
                if (board[0][i] != 0 && board[0][i] == board[1][i] && board[1][i] == board[2][i]) {
                    return board[0][i];
                }
            }

            if (board[0][0] != 0 && board[0][0] == board[1][1] && board[1][1] == board[2][2]) {
                return board[0][0];
            }
            if (board[0][2] != 0 && board[0][2] == board[1][1] && board[1][1] == board[2][0]) {
                return board[0][2];
            }
            return 0;
        }

        private boolean isBoardFull() {
            for (int row = 0; row < BOARD_SIZE; row++) {
                for (int col = 0; col < BOARD_SIZE; col++) {
                    if (board[row][col] == 0) {
                        return false;
                    }
                }
            }
            return true;
        }

        private String symbolFor(int player) {
            return player == 1 ? "X" : "O";
        }
    }
}
