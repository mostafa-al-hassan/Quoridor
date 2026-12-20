package quoridian.gui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import quoridian.ai.SearchStats;

/**
 * (Dev C) The game screen: board, turn indicator, walls left, messages and game controls.
 * It owns a {@link GameController} and listens to it.
 */
final class GameView extends BorderPane implements GameController.Listener {

    private static final int WALLS_PER_PLAYER = 10;

    private final GameController controller;
    private final BoardCanvas board;

    private final Label turnLabel = new Label();
    private final Label messageLabel = new Label();
    private final Label statsLabel = new Label();
    private final PlayerCard[] cards = new PlayerCard[2];
    private final Button undoButton = Theme.button("Undo");
    private final Button redoButton = Theme.button("Redo");

    GameView(GameConfig config, Runnable onBackToMenu) {
        setStyle("-fx-background-color: " + Theme.css(Theme.WINDOW_BG) + ";");
        controller = new GameController(config, Platform::runLater, this);
        board = new BoardCanvas(controller);

        // ---- top: turn indicator + message
        turnLabel.setTextFill(Theme.TEXT);
        turnLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");
        messageLabel.setTextFill(Theme.TEXT_DIM);
        messageLabel.setStyle("-fx-font-size: 14px;");
        messageLabel.setWrapText(true);
        VBox top = new VBox(2, turnLabel, messageLabel);
        top.setPadding(new Insets(14, 20, 8, 20));
        setTop(top);

        // ---- center: board
        StackPane center = new StackPane(board);
        center.setPadding(new Insets(0, 10, 16, 20));
        setCenter(center);

        // ---- right: players, controls, help
        cards[0] = new PlayerCard(0);
        cards[1] = new PlayerCard(1);

        Button newGame = Theme.button("New Game");
        Button menu = Theme.button("Main Menu");
        newGame.setOnAction(e -> controller.reset());
        menu.setOnAction(e -> {
            controller.dispose();
            onBackToMenu.run();
        });
        undoButton.setOnAction(e -> controller.undo());
        redoButton.setOnAction(e -> controller.redo());
        HBox undoRedo = new HBox(8, undoButton, redoButton);
        HBox.setHgrow(undoButton, Priority.ALWAYS);
        HBox.setHgrow(redoButton, Priority.ALWAYS);

        statsLabel.setTextFill(Theme.TEXT_DIM);
        statsLabel.setStyle("-fx-font-size: 12px;");
        statsLabel.setWrapText(true);

        Label help = new Label(
                "How to play\n"
                        + "\u2022 Click a green square to move.\n"
                        + "\u2022 Hover a groove between squares to preview a wall, click to place it.\n"
                        + "\u2022 Right-click or press R to rotate a wall where grooves cross.\n"
                        + "\u2022 Ctrl+Z / Ctrl+Y: undo / redo.");
        help.setTextFill(Theme.TEXT_DIM);
        help.setStyle("-fx-font-size: 12px;");
        help.setWrapText(true);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox right = new VBox(12, cards[1], cards[0], statsLabel, spacer, undoRedo, newGame, menu, help);
        right.setPadding(new Insets(0, 20, 16, 10));
        right.setPrefWidth(270);
        right.setMinWidth(270);
        setRight(right);

        controller.start();
    }

    /** Keyboard shortcuts, forwarded from the scene by {@link MainApp}. */
    void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.R) {
            board.toggleOrientation();
        } else if (e.isControlDown() && e.getCode() == KeyCode.Z) {
            controller.undo();
        } else if (e.isControlDown() && e.getCode() == KeyCode.Y) {
            controller.redo();
        }
    }

    /** Stop background work (called when leaving the game screen). */
    void dispose() {
        controller.dispose();
    }

    // ------------------------------------------------------------ controller callbacks

    @Override
    public void onStateChanged() {
        turnLabel.setText(controller.turnText());
        if (controller.isGameOver()) {
            turnLabel.setTextFill(Color.web("#ffd54a"));
        } else {
            turnLabel.setTextFill(Theme.TEXT);
        }
        // Stale messages (e.g. an old "invalid move") are cleared on every new position.
        messageLabel.setText("");
        int current = controller.state().currentPlayer();
        for (int p = 0; p < 2; p++) {
            cards[p].update(!controller.isGameOver() && p == current);
        }
        undoButton.setDisable(!controller.canUndo());
        redoButton.setDisable(!controller.canRedo());
        updateStats();
        board.refresh();
    }

    @Override
    public void onMessage(String text, boolean error) {
        messageLabel.setText(text);
        messageLabel.setTextFill(error ? Theme.BAD : Theme.TEXT_DIM);
    }

    @Override
    public void onAiThinking(boolean thinking) {
        undoButton.setDisable(thinking || !controller.canUndo());
        redoButton.setDisable(thinking || !controller.canRedo());
        if (thinking) {
            messageLabel.setText("");
        }
    }

    private void updateStats() {
        if (!controller.config().vsComputer()) {
            statsLabel.setText("");
            return;
        }
        SearchStats st = controller.lastAiStats();
        String text = "AI: " + controller.aiName();
        if (st != null && st.elapsedMillis() > 0) {
            text += "\nLast move: " + st.elapsedMillis() + " ms";
            if (st.nodes() > 0) {
                text += ", " + st.nodes() + " nodes, depth " + st.depthReached();
            }
        }
        statsLabel.setText(text);
    }

    // ------------------------------------------------------------ player card

    /** One player's panel: name, color dot, walls-left counter and wall icons. */
    private final class PlayerCard extends VBox {

        private final int player;
        private final Label nameLabel = new Label();
        private final Label wallsLabel = new Label();
        private final Rectangle[] icons = new Rectangle[WALLS_PER_PLAYER];

        PlayerCard(int player) {
            super(6);
            this.player = player;
            setPadding(new Insets(10, 12, 10, 12));

            Circle dot = new Circle(8, Theme.playerColor(player));
            nameLabel.setTextFill(Theme.TEXT);
            nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
            HBox header = new HBox(8, dot, nameLabel);
            header.setAlignment(Pos.CENTER_LEFT);

            wallsLabel.setTextFill(Theme.TEXT_DIM);
            wallsLabel.setStyle("-fx-font-size: 13px;");

            HBox row = new HBox(4);
            for (int i = 0; i < WALLS_PER_PLAYER; i++) {
                icons[i] = new Rectangle(8, 22);
                icons[i].setArcWidth(3);
                icons[i].setArcHeight(3);
                row.getChildren().add(icons[i]);
            }
            getChildren().addAll(header, wallsLabel, row);
            update(false);
        }

        void update(boolean active) {
            String side = player == 0 ? "bottom, blue" : "top, red";
            nameLabel.setText(controller.playerName(player));
            int left = controller.wallsLeft(player);
            wallsLabel.setText("Walls left: " + left + "   (" + side + ")");
            for (int i = 0; i < WALLS_PER_PLAYER; i++) {
                icons[i].setFill(i < left ? Theme.WALL : Color.web("#454d63"));
            }
            setStyle("-fx-background-color: " + Theme.css(Theme.PANEL_BG) + "; -fx-background-radius: 10;"
                    + (active ? "-fx-border-color: #ffd54a; -fx-border-width: 2; -fx-border-radius: 10;" : ""));
        }
    }
}
