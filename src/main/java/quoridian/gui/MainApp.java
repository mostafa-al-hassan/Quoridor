package quoridian.gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * (Dev C) GUI entry point. One window with two screens: the menu ({@link MenuView}) and the
 * game ({@link GameView}). Run with {@code mvn javafx:run}.
 */
public class MainApp extends Application {

    private Stage stage;
    private GameView currentGame;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        primaryStage.setTitle("Quoridor");
        primaryStage.setResizable(false);
        showMenu();
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (currentGame != null) {
            currentGame.dispose(); // do not leave an AI thread working on exit
        }
    }

    private void showMenu() {
        if (currentGame != null) {
            currentGame.dispose();
            currentGame = null;
        }
        stage.setScene(new Scene(new MenuView(this::startGame), 560, 600));
        stage.centerOnScreen();
    }

    private void startGame(GameConfig config) {
        currentGame = new GameView(config, this::showMenu);
        // No explicit size: the window fits the board + side panel.
        Scene scene = new Scene(currentGame);
        scene.setOnKeyPressed(e -> currentGame.onKey(e));
        stage.setScene(scene);
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
