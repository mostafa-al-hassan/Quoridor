package quoridian.gui;

import java.util.List;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import quoridian.engine.model.BoardState;
import quoridian.engine.model.Orientation;
import quoridian.engine.model.Pawn;
import quoridian.engine.model.Position;
import quoridian.engine.model.Wall;

/**
 * (Dev C) Draws the board and turns mouse input into moves.
 *
 * <p>Controls (no mode switch needed):</p>
 * <ul>
 *   <li>Click a highlighted square to move the pawn.</li>
 *   <li>Hover the groove between squares to preview a wall (green = legal, red = illegal)
 *       and click to place it. Where a horizontal and a vertical groove meet, the wall
 *       direction follows {@link #toggleOrientation()} (right-click or key R).</li>
 * </ul>
 *
 * <p>Geometry: square (r, c) is drawn at row r from the top, column c from the left; the
 * grooves between squares are {@link #GAP} wide. {@code H(r,c)} lies below row r over columns
 * c and c+1; {@code V(r,c)} lies right of column c over rows r and r+1 (see {@link Wall}).</p>
 */
final class BoardCanvas extends Canvas {

    static final double CELL = 50;
    static final double GAP = 10;
    static final double MARGIN = 14;
    static final double UNIT = CELL + GAP;
    static final double SIZE = 2 * MARGIN + 9 * CELL + 8 * GAP;
    /** Wall hover zone reaches this far into the squares next to a groove. */
    private static final double HIT_EDGE = 6;

    private static final int NONE = 0;
    private static final int IN_CELL = 1;
    private static final int IN_GAP = 2;

    private final GameController controller;

    private Position hoverCell;
    private Wall hoverWall;
    private boolean hoverWallOk;
    private boolean horizontalAtCorner = true;
    private double mouseX = -1;
    private double mouseY = -1;

    BoardCanvas(GameController controller) {
        super(SIZE, SIZE);
        this.controller = controller;

        setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
            updateHover();
            draw();
        });
        setOnMouseDragged(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
            updateHover();
            draw();
        });
        setOnMouseExited(e -> {
            mouseX = -1;
            mouseY = -1;
            updateHover();
            draw();
        });
        setOnMouseClicked(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
            if (e.getButton() == MouseButton.SECONDARY) {
                toggleOrientation();
                return;
            }
            if (e.getButton() != MouseButton.PRIMARY) {
                return;
            }
            updateHover();
            if (hoverCell != null) {
                controller.tryMove(hoverCell);
            } else if (hoverWall != null) {
                controller.tryWall(hoverWall);
            }
            updateHover();
            draw();
        });
    }

    /** Switch the wall direction used where horizontal and vertical grooves meet. */
    void toggleOrientation() {
        horizontalAtCorner = !horizontalAtCorner;
        updateHover();
        draw();
    }

    /** Recompute the hover state and redraw (call after the game state changed). */
    void refresh() {
        updateHover();
        draw();
    }

    // ------------------------------------------------------------ hit testing

    /** Classifies one coordinate: {kind, index}. For IN_GAP the index is the groove number
     *  (groove i lies between square i and square i+1). */
    private static int[] classify(double v) {
        double o = v - MARGIN;
        if (o < 0 || o > 9 * CELL + 8 * GAP) {
            return new int[] {NONE, 0};
        }
        int k = Math.min(8, (int) Math.floor(o / UNIT));
        double t = o - k * UNIT;
        if (t < CELL) {
            if (t < HIT_EDGE && k > 0) {
                return new int[] {IN_GAP, k - 1};
            }
            if (t > CELL - HIT_EDGE && k < 8) {
                return new int[] {IN_GAP, k};
            }
            return new int[] {IN_CELL, k};
        }
        return k < 8 ? new int[] {IN_GAP, k} : new int[] {NONE, 0};
    }

    /** Which wall anchor (0..7) a position along a groove belongs to: the wall spans the
     *  two squares nearest the pointer. {@code k} = square index under the pointer. */
    private static int anchorAlong(double v, int k) {
        double t = (v - MARGIN) - k * UNIT;
        int a = t < CELL / 2 ? k - 1 : k;
        return Math.max(0, Math.min(7, a));
    }

    private void updateHover() {
        hoverCell = null;
        hoverWall = null;
        hoverWallOk = false;
        if (mouseX < 0 || !controller.isHumanTurn()) {
            return;
        }
        int[] cx = classify(mouseX); // column classification
        int[] cy = classify(mouseY); // row classification

        if (cx[0] == IN_CELL && cy[0] == IN_CELL) {
            hoverCell = new Position(cy[1], cx[1]);
        } else if (cx[0] == IN_GAP && cy[0] == IN_CELL) {
            // Vertical groove between two columns, alongside row cy[1]: a vertical wall.
            hoverWall = new Wall(Orientation.V, anchorAlong(mouseY, cy[1]), cx[1]);
        } else if (cx[0] == IN_CELL && cy[0] == IN_GAP) {
            // Horizontal groove between two rows, under column cx[1]: a horizontal wall.
            hoverWall = new Wall(Orientation.H, cy[1], anchorAlong(mouseX, cx[1]));
        } else if (cx[0] == IN_GAP && cy[0] == IN_GAP) {
            // Crossing of two grooves: direction chosen by the toggle.
            hoverWall = new Wall(horizontalAtCorner ? Orientation.H : Orientation.V, cy[1], cx[1]);
        }
        if (hoverWall != null) {
            hoverWallOk = controller.canPlaceWall(hoverWall);
        }
    }

    // ------------------------------------------------------------ drawing

    private static double cellX(int col) {
        return MARGIN + col * UNIT;
    }

    private static double cellY(int row) {
        return MARGIN + row * UNIT;
    }

    private static double[] wallRect(Wall w) {
        if (w.orientation() == Orientation.H) {
            return new double[] {cellX(w.c()), cellY(w.r()) + CELL, 2 * CELL + GAP, GAP};
        }
        return new double[] {cellX(w.c()) + CELL, cellY(w.r()), GAP, 2 * CELL + GAP};
    }

    void draw() {
        GraphicsContext g = getGraphicsContext2D();
        BoardState s = controller.state();

        // Board background
        g.setFill(Theme.BOARD_BG);
        g.fillRoundRect(0, 0, SIZE, SIZE, 18, 18);

        // Squares (goal rows tinted with the color of the player heading there)
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                g.setFill(r == 0 ? Theme.CELL_GOAL_P1 : r == 8 ? Theme.CELL_GOAL_P2 : Theme.CELL);
                g.fillRoundRect(cellX(c), cellY(r), CELL, CELL, 8, 8);
            }
        }

        // Legal destinations of the player to move
        List<Position> targets = controller.legalTargets();
        for (Position p : targets) {
            boolean hot = p.equals(hoverCell);
            g.setFill(hot ? Color.web(Theme.css(Theme.HIGHLIGHT), 0.55) : Color.web(Theme.css(Theme.HIGHLIGHT), 0.28));
            g.fillRoundRect(cellX(p.col()), cellY(p.row()), CELL, CELL, 8, 8);
            g.setFill(Color.web(Theme.css(Theme.HIGHLIGHT), hot ? 1.0 : 0.8));
            double d = hot ? 20 : 14;
            g.fillOval(cellX(p.col()) + (CELL - d) / 2, cellY(p.row()) + (CELL - d) / 2, d, d);
        }

        // Walls on the board
        for (Wall w : s.walls()) {
            drawWall(g, w, Theme.WALL, Theme.WALL_EDGE, 1.0);
        }

        // Wall preview under the pointer
        if (hoverWall != null) {
            Color c = hoverWallOk ? Theme.OK : Theme.BAD;
            drawWall(g, hoverWall, c, c.darker(), 0.75);
        }

        // Pawns (the pawn of the player to move gets a ring)
        for (Pawn p : s.pawns()) {
            drawPawn(g, p, !s.isTerminal() && p.player().ordinal() == s.currentPlayer());
        }

        if (controller.isGameOver()) {
            drawGameOver(g);
        }
    }

    private void drawWall(GraphicsContext g, Wall w, Color fill, Color edge, double alpha) {
        double[] r = wallRect(w);
        g.setGlobalAlpha(alpha);
        g.setFill(fill);
        g.fillRoundRect(r[0], r[1], r[2], r[3], 6, 6);
        g.setStroke(edge);
        g.setLineWidth(1.2);
        g.strokeRoundRect(r[0], r[1], r[2], r[3], 6, 6);
        g.setGlobalAlpha(1.0);
    }

    private void drawPawn(GraphicsContext g, Pawn p, boolean toMove) {
        double cx = cellX(p.position().col()) + CELL / 2;
        double cy = cellY(p.position().row()) + CELL / 2;
        double rad = CELL * 0.34;
        Color color = Theme.playerColor(p.player().ordinal());

        if (toMove) {
            g.setStroke(Color.web("#ffd54a"));
            g.setLineWidth(3);
            g.strokeOval(cx - rad - 4, cy - rad - 4, 2 * (rad + 4), 2 * (rad + 4));
        }
        g.setFill(Color.color(0, 0, 0, 0.3)); // soft shadow
        g.fillOval(cx - rad + 2, cy - rad + 3, 2 * rad, 2 * rad);
        g.setFill(color);
        g.fillOval(cx - rad, cy - rad, 2 * rad, 2 * rad);
        g.setStroke(color.darker().darker());
        g.setLineWidth(2);
        g.strokeOval(cx - rad, cy - rad, 2 * rad, 2 * rad);
        g.setFill(Color.color(1, 1, 1, 0.35)); // highlight
        g.fillOval(cx - rad * 0.55, cy - rad * 0.65, rad * 0.7, rad * 0.5);
    }

    private void drawGameOver(GraphicsContext g) {
        g.setFill(Color.color(0, 0, 0, 0.62));
        g.fillRoundRect(0, 0, SIZE, SIZE, 18, 18);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(Color.web("#ffd54a"));
        g.setFont(Font.font("System", FontWeight.BOLD, 44));
        g.fillText(controller.winnerText(), SIZE / 2, SIZE / 2 - 4);
        g.setFill(Theme.TEXT);
        g.setFont(Font.font("System", FontWeight.NORMAL, 18));
        g.fillText("Press \"New Game\" to play again", SIZE / 2, SIZE / 2 + 34);
    }
}
