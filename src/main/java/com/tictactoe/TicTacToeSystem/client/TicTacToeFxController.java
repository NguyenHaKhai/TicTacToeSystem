package com.tictactoe.TicTacToeSystem.client;

import static javafx.util.Duration.seconds;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

public class TicTacToeFxController {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private Button[][] buttons;
    private Timeline refreshTimer;
    private String gameId;
    private int player;

    @FXML
    private TextField serverUrlField;

    @FXML
    private TextField gameIdField;

    @FXML
    private Label playerLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Button createGameButton;

    @FXML
    private Button joinGameButton;

    @FXML
    private Button button00;

    @FXML
    private Button button01;

    @FXML
    private Button button02;

    @FXML
    private Button button10;

    @FXML
    private Button button11;

    @FXML
    private Button button12;

    @FXML
    private Button button20;

    @FXML
    private Button button21;

    @FXML
    private Button button22;

    @FXML
    void initialize() {
        buttons = new Button[][] {
                { button00, button01, button02 },
                { button10, button11, button12 },
                { button20, button21, button22 }
        };
        clearBoard();
        setBoardDisabled(true);
        statusLabel.setText("Create a game or join an existing game.");
    }

    @FXML
    void createGame(ActionEvent event) {
        runInBackground(() -> {
            JoinGameResponse response = post("/games", "", JoinGameResponse.class);
            Platform.runLater(() -> enterGame(response));
        });
    }

    @FXML
    void joinGame(ActionEvent event) {
        String requestedGameId = gameIdField.getText().trim();
        if (requestedGameId.isEmpty()) {
            statusLabel.setText("Enter a game id to join.");
            return;
        }

        runInBackground(() -> {
            JoinGameResponse response = post("/games/" + requestedGameId + "/join", "", JoinGameResponse.class);
            Platform.runLater(() -> enterGame(response));
        });
    }

    @FXML
    void pickedButton00(ActionEvent event) {
        makeMove(0, 0);
    }

    @FXML
    void pickedButton01(ActionEvent event) {
        makeMove(0, 1);
    }

    @FXML
    void pickedButton02(ActionEvent event) {
        makeMove(0, 2);
    }

    @FXML
    void pickedButton10(ActionEvent event) {
        makeMove(1, 0);
    }

    @FXML
    void pickedButton11(ActionEvent event) {
        makeMove(1, 1);
    }

    @FXML
    void pickedButton12(ActionEvent event) {
        makeMove(1, 2);
    }

    @FXML
    void pickedButton20(ActionEvent event) {
        makeMove(2, 0);
    }

    @FXML
    void pickedButton21(ActionEvent event) {
        makeMove(2, 1);
    }

    @FXML
    void pickedButton22(ActionEvent event) {
        makeMove(2, 2);
    }

    private void enterGame(JoinGameResponse response) {
        gameId = response.gameId();
        player = response.player();
        gameIdField.setText(gameId);
        playerLabel.setText("You are " + response.symbol());
        applyGameState(response.game());
        startRefreshTimer();
    }

    private void makeMove(int row, int col) {
        if (gameId == null || player == 0) {
            statusLabel.setText("Create or join a game first.");
            return;
        }

        MovePayload move = new MovePayload(row, col, player);
        runInBackground(() -> {
            GameStateResponse response = post(
                    "/games/" + gameId + "/move",
                    objectMapper.writeValueAsString(move),
                    GameStateResponse.class);
            Platform.runLater(() -> applyGameState(response));
        });
    }

    private void refreshGame() {
        if (gameId == null) {
            return;
        }

        runInBackground(() -> {
            GameStateResponse response = get("/games/" + gameId, GameStateResponse.class);
            Platform.runLater(() -> applyGameState(response));
        });
    }

    private void applyGameState(GameStateResponse game) {
        for (int row = 0; row < buttons.length; row++) {
            for (int col = 0; col < buttons[row].length; col++) {
                buttons[row][col].setText(symbolFor(game.board()[row][col]));
            }
        }

        boolean yourTurn = game.playerTwoJoined() && !game.finished() && game.currentPlayer() == player;
        setBoardDisabled(!yourTurn);
        statusLabel.setText(game.message());
    }

    private void startRefreshTimer() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
        refreshTimer = new Timeline(new KeyFrame(seconds(1), event -> refreshGame()));
        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    private void setBoardDisabled(boolean disabled) {
        for (Button[] row : buttons) {
            for (Button button : row) {
                button.setDisable(disabled);
            }
        }
    }

    private void clearBoard() {
        for (Button[] row : buttons) {
            for (Button button : row) {
                button.setText("");
            }
        }
    }

    private String symbolFor(int value) {
        if (value == 1) {
            return "X";
        }
        if (value == 2) {
            return "O";
        }
        return "";
    }

    private <T> T get(String path, Class<T> responseType) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        return send(request, responseType);
    }

    private <T> T post(String path, String body, Class<T> responseType) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body == null || body.isBlank() ? "{}" : body))
                .build();
        return send(request, responseType);
    }

    private <T> T send(HttpRequest request, Class<T> responseType) throws IOException, InterruptedException {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException(errorMessage(response.body(), response.statusCode()));
        }
        return objectMapper.readValue(response.body(), responseType);
    }

    private String errorMessage(String body, int statusCode) {
        try {
            ErrorResponse error = objectMapper.readValue(body, ErrorResponse.class);
            if (error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (IOException ignored) {
        }
        return "Server returned HTTP " + statusCode;
    }

    private URI uri(String path) {
        String baseUrl = serverUrlField.getText().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return URI.create(baseUrl + path);
    }

    private void runInBackground(ThrowingRunnable task) {
        Thread thread = new Thread(() -> {
            try {
                task.run();
            } catch (Exception exception) {
                Platform.runLater(() -> statusLabel.setText(exception.getMessage()));
            }
        });
        thread.setDaemon(true);
        thread.start();
    }

    private record MovePayload(int row, int col, int player) {
    }

    private record JoinGameResponse(String gameId, int player, String symbol, GameStateResponse game) {
    }

    private record GameStateResponse(
            String gameId,
            int[][] board,
            int currentPlayer,
            int winner,
            boolean draw,
            boolean finished,
            boolean playerTwoJoined,
            String message) {
    }

    private record ErrorResponse(String message) {
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
