package quoridian.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import quoridian.ai.AIFactory;
import quoridian.ai.AILevel;
import quoridian.ai.IAI;
import quoridian.engine.model.*;
import quoridian.engine.rules.GameImpl;
import quoridian.engine.rules.LegalMoveGenImpl;
import quoridian.engine.rules.interfaces.LegalMoveGen;

/** Main JavaFX application: human-vs-AI Quoridor game. */
public class MainApp extends Application {
    private final GameImpl game = new GameImpl();
    private final LegalMoveGen moveGenerator = new LegalMoveGenImpl();
    private final ExecutorService aiExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "quoridor-ai");
        thread.setDaemon(true);
        return thread;
    });

    private BoardState state;
    private IAI ai;
    private BoardPane board;
    private Label statusLabel;
    private Label wallsLabel;
    private Label aiInfoLabel;
    private ComboBox<AILevel> levelBox;
    private Button wallModeButton;
    private Button orientationButton;
    private boolean wallMode;
    private Orientation wallOrientation = Orientation.H;
    private boolean aiThinking;
    private Task<Move> activeAiTask;

    @Override
    public void start(Stage stage) {
        ai = AIFactory.create(AILevel.MEDIUM);
        state = newGame();
        board = new BoardPane();
        board.setPawnClick(this::handlePawnClick);
        board.setWallClick(this::handleWallClick);

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(18));
        root.setStyle("-fx-background-color: linear-gradient(to bottom right, #182333, #26394d);");
        root.setTop(createHeader());
        root.setCenter(board);
        BorderPane.setAlignment(board, Pos.CENTER);
        root.setBottom(createFooter());

        render();
        stage.setTitle("Quoridor — Human vs AI");
        stage.setMinWidth(760);
        stage.setMinHeight(800);
        stage.setScene(new Scene(root, 850, 900));
        stage.show();
    }

    private VBox createHeader() {
        Label title = new Label("QUORIDOR");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 27px; -fx-font-weight: bold; -fx-letter-spacing: 3px;");
        statusLabel = new Label();
        statusLabel.setStyle("-fx-text-fill: #e7edf5; -fx-font-size: 14px; -fx-font-weight: bold;");
        wallsLabel = new Label();
        wallsLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 13px;");
        VBox header = new VBox(7, title, statusLabel, wallsLabel);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(0, 0, 18, 0));
        return header;
    }

    private VBox createFooter() {
        levelBox = new ComboBox<>();
        levelBox.getItems().setAll(AILevel.values());
        levelBox.setValue(AILevel.MEDIUM);
        levelBox.setOnAction(e -> {
            ai = AIFactory.create(levelBox.getValue());
            aiInfoLabel.setText("AI: " + ai.name());
        });

        wallModeButton = new Button("Place Wall: OFF");
        wallModeButton.setOnAction(e -> {
            wallMode = !wallMode;
            wallModeButton.setText("Place Wall: " + (wallMode ? "ON" : "OFF"));
            render();
        });

        orientationButton = new Button("Wall: Horizontal");
        orientationButton.setOnAction(e -> {
            wallOrientation = wallOrientation == Orientation.H ? Orientation.V : Orientation.H;
            orientationButton.setText("Wall: " + (wallOrientation == Orientation.H ? "Horizontal" : "Vertical"));
            render();
        });

        Button resetButton = new Button("New Game");
        resetButton.setOnAction(e -> resetGame());
        styleButton(wallModeButton);
        styleButton(orientationButton);
        styleButton(resetButton);

        HBox controls = new HBox(10,
                new Label("AI Level:"), levelBox,
                new Separator(), wallModeButton, orientationButton, resetButton);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(18, 0, 8, 0));
        controls.getChildren().get(0).setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        aiInfoLabel = new Label("AI: " + ai.name());
        aiInfoLabel.setStyle("-fx-text-fill: #aab9ca; -fx-font-size: 11px;");
        Label help = new Label("Move: click a green square  •  Wall: enable Place Wall, choose orientation, then click a green slot");
        help.setStyle("-fx-text-fill: #d4deea; -fx-font-size: 11px;");
        VBox footer = new VBox(7, controls, aiInfoLabel, help);
        footer.setAlignment(Pos.CENTER);
        return footer;
    }

    private void styleButton(Button button) {
        button.setStyle("-fx-background-color: #e6edf5; -fx-text-fill: #1e293b; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 8 12 8 12;");
    }

    private BoardState newGame() {
        return new BoardState(
                List.of(new Pawn(new Position(8, 4), Player.P1, 0),
                        new Pawn(new Position(0, 4), Player.P2, 8)),
                Set.of(), new int[]{10, 10}, 0);
    }

    private void render() {
        if (board == null || state == null) return;
        List<PawnMove> pawnMoves = new ArrayList<>();
        if (!state.isTerminal() && state.currentPlayer() == 0 && !aiThinking && !wallMode) {
            for (Move move : moveGenerator.pawnMoves(state)) pawnMoves.add((PawnMove) move);
        }
        List<WallPlacement> wallMoves = (!state.isTerminal() && state.currentPlayer() == 0 && !aiThinking)
                ? moveGenerator.wallPlacements(state) : List.of();
        board.render(state, pawnMoves, wallMoves, wallMode && !aiThinking, wallOrientation);
        board.setInputEnabled(!aiThinking && !state.isTerminal() && state.currentPlayer() == 0);
        int[] remaining = state.wallsLeft();
        wallsLabel.setText("Your walls: " + remaining[0] + "     •     AI walls: " + remaining[1]);
        if (state.isTerminal()) {
            statusLabel.setText(state.winner() == Player.P1 ? "You win! 🎉" : "AI wins! Try again.");
        } else if (aiThinking) {
            statusLabel.setText("AI is thinking...");
        } else {
            statusLabel.setText(state.currentPlayer() == 0 ? "Your turn — Blue" : "AI turn — Red");
        }
    }

    private void handlePawnClick(Position destination) {
        if (aiThinking || state.isTerminal() || state.currentPlayer() != 0 || wallMode) return;
        for (Move move : moveGenerator.pawnMoves(state)) {
            PawnMove pawnMove = (PawnMove) move;
            if (pawnMove.to().equals(destination)) {
                applyHumanMove(pawnMove);
                return;
            }
        }
    }

    private void handleWallClick(Wall wall) {
        if (aiThinking || state.isTerminal() || state.currentPlayer() != 0 || !wallMode) return;
        for (WallPlacement placement : moveGenerator.wallPlacements(state)) {
            if (placement.wall().equals(wall)) {
                applyHumanMove(placement);
                wallMode = false;
                wallModeButton.setText("Place Wall: OFF");
                return;
            }
        }
    }

    private void applyHumanMove(Move move) {
        try {
            state = game.applyMove(state, move);
            wallMode = false;
            wallModeButton.setText("Place Wall: OFF");
            render();
            if (!state.isTerminal()) runAiTurn();
        } catch (IllegalArgumentException ex) {
            showError("Invalid move", ex.getMessage());
        }
    }

    /** Runs AI search off the JavaFX Application Thread to keep the UI responsive. */
    private void runAiTurn() {
        aiThinking = true;
        render();
        BoardState snapshot = state.clone();
        IAI currentAi = ai;
        Task<Move> task = new Task<>() {
            @Override protected Move call() { return currentAi.chooseMove(snapshot); }
        };
        activeAiTask = task;
        task.setOnSucceeded(event -> {
            if (activeAiTask != task) return;
            activeAiTask = null;
            aiThinking = false;
            try {
                if (!state.isTerminal() && state.currentPlayer() == 1) {
                    state = game.applyMove(state, task.getValue());
                }
                render();
            } catch (RuntimeException ex) {
                render();
                showError("AI move failed", ex.getMessage());
            }
        });
        task.setOnFailed(event -> {
            if (activeAiTask != task) return;
            activeAiTask = null;
            aiThinking = false;
            render();
            Throwable error = task.getException();
            showError("AI error", error == null ? "Unknown AI error" : error.getMessage());
        });
        aiExecutor.execute(task);
    }

    private void resetGame() {
        if (activeAiTask != null) {
            activeAiTask.cancel(true);
            activeAiTask = null;
        }
        aiThinking = false;
        state = newGame();
        wallMode = false;
        wallModeButton.setText("Place Wall: OFF");
        render();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message == null ? "An unexpected error occurred." : message);
        alert.show();
    }

    @Override
    public void stop() {
        aiExecutor.shutdownNow();
    }

    public static void main(String[] args) { launch(args); }
}
