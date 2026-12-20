package quoridian.gui;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Consumer;

import javafx.geometry.Pos;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import quoridian.engine.model.*;

/** JavaFX rendering and mouse input for the 9x9 Quoridor board. */
final class BoardPane extends StackPane {
    private static final int SIZE = 9;
    private static final double CELL = 54;
    private static final double GAP = 12;
    private static final double STEP = CELL + GAP;
    private static final double BOARD_SIZE = SIZE * CELL + (SIZE - 1) * GAP;

    private final GridPane cells = new GridPane();
    private final Pane overlay = new Pane();
    private Consumer<Position> pawnClick = p -> {};
    private Consumer<Wall> wallClick = w -> {};
    private boolean inputEnabled = true;

    BoardPane() {
        setAlignment(Pos.CENTER);
        setMinSize(BOARD_SIZE, BOARD_SIZE);
        setPrefSize(BOARD_SIZE, BOARD_SIZE);
        setMaxSize(BOARD_SIZE, BOARD_SIZE);
        setStyle("-fx-background-color: #c9a875; -fx-background-radius: 10; -fx-padding: 0;");
        cells.setHgap(GAP);
        cells.setVgap(GAP);
        cells.setPrefSize(BOARD_SIZE, BOARD_SIZE);
        cells.setMinSize(BOARD_SIZE, BOARD_SIZE);
        cells.setMaxSize(BOARD_SIZE, BOARD_SIZE);
        overlay.setPrefSize(BOARD_SIZE, BOARD_SIZE);
        overlay.setMinSize(BOARD_SIZE, BOARD_SIZE);
        overlay.setMaxSize(BOARD_SIZE, BOARD_SIZE);
        getChildren().addAll(cells, overlay);
        buildCells();
    }

    void setPawnClick(Consumer<Position> callback) { pawnClick = callback; }
    void setWallClick(Consumer<Wall> callback) { wallClick = callback; }
    void setInputEnabled(boolean enabled) { inputEnabled = enabled; }

    private void buildCells() {
        cells.getChildren().clear();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                final Position position = new Position(r, c);
                StackPane square = new StackPane();
                square.setPrefSize(CELL, CELL);
                square.setMinSize(CELL, CELL);
                square.setStyle("-fx-background-color: #f2dfb7; -fx-background-radius: 5; -fx-border-color: #b28b59; -fx-border-radius: 5;");
                square.setOnMouseClicked(e -> {
                    if (inputEnabled) pawnClick.accept(position);
                });
                cells.add(square, c, r);
            }
        }
    }

    void render(BoardState state, List<PawnMove> legalPawnMoves,
                List<WallPlacement> legalWalls, boolean wallMode, Orientation orientation) {
        overlay.getChildren().clear();
        Set<Position> destinations = new HashSet<>();
        for (PawnMove move : legalPawnMoves) destinations.add(move.to());

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                StackPane square = (StackPane) cells.getChildren().get(r * SIZE + c);
                square.getChildren().clear();
                Position pos = new Position(r, c);
                if (destinations.contains(pos)) {
                    Circle hint = new Circle(8, Color.rgb(35, 160, 85, 0.65));
                    square.getChildren().add(hint);
                }
                for (Pawn pawn : state.pawns()) {
                    if (pawn.position().equals(pos)) {
                        Circle piece = new Circle(17);
                        piece.setFill(pawn.player() == Player.P1 ? Color.web("#2563a6") : Color.web("#c84b43"));
                        piece.setStroke(Color.WHITE);
                        piece.setStrokeWidth(2.5);
                        piece.setEffect(new javafx.scene.effect.DropShadow(4, Color.rgb(0, 0, 0, .35)));
                        Text label = new Text(pawn.player() == Player.P1 ? "1" : "2");
                        label.setFill(Color.WHITE);
                        label.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
                        square.getChildren().addAll(piece, label);
                    }
                }
            }
        }

        // Existing walls are drawn over the board grooves.
        for (Wall wall : state.walls()) addWallShape(wall, Color.web("#6b4226"), false);

        // Only show legal wall targets when the player has selected wall mode.
        if (wallMode) {
            for (WallPlacement placement : legalWalls) {
                Wall wall = placement.wall();
                if (wall.orientation() != orientation) continue;
                Rectangle target = wallRectangle(wall, Color.rgb(35, 160, 85, 0.30));
                target.setStroke(Color.rgb(20, 120, 60, 0.85));
                target.setStrokeWidth(1.5);
                target.setArcWidth(6);
                target.setArcHeight(6);
                target.setOnMouseClicked(e -> {
                    e.consume();
                    if (inputEnabled) wallClick.accept(wall);
                });
                overlay.getChildren().add(target);
            }
        }
    }

    private void addWallShape(Wall wall, Color color, boolean interactive) {
        Rectangle shape = wallRectangle(wall, color);
        shape.setArcWidth(5);
        shape.setArcHeight(5);
        overlay.getChildren().add(shape);
    }

    private Rectangle wallRectangle(Wall wall, Color color) {
        double x, y, width, height;
        if (wall.orientation() == Orientation.H) {
            x = wall.c() * STEP;
            y = (wall.r() + 1) * STEP - GAP / 2.0;
            width = 2 * CELL + GAP;
            height = GAP;
        } else {
            x = (wall.c() + 1) * STEP - GAP / 2.0;
            y = wall.r() * STEP;
            width = GAP;
            height = 2 * CELL + GAP;
        }
        Rectangle rectangle = new Rectangle(x, y, width, height);
        rectangle.setFill(color);
        return rectangle;
    }
}
