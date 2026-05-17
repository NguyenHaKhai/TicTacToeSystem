package com.tictactoe.TicTacToeSystem.client;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class TicTacToeFxApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(fxmlUrl());
        Scene scene = new Scene(loader.load(), 520, 560);
        stage.setTitle("LAN TicTacToe");
        stage.setScene(scene);
        stage.show();
    }

    private URL fxmlUrl() throws IOException {
        URL classpathResource = getClass().getResource("/gui/basicTTT.fxml");
        if (classpathResource != null) {
            return classpathResource;
        }
        return Path.of("src/gui/basicTTT.fxml").toUri().toURL();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
