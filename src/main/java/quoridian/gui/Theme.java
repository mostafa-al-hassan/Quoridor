package quoridian.gui;

import javafx.scene.control.Button;
import javafx.scene.paint.Color;

/** (Dev C) Colors and small style helpers shared by the GUI classes. */
final class Theme {

    private Theme() {
    }

    static final Color WINDOW_BG = Color.web("#1f2430");
    static final Color PANEL_BG = Color.web("#2a3040");
    static final Color BOARD_BG = Color.web("#3a2a1c");
    static final Color CELL = Color.web("#e9d8b4");
    static final Color CELL_GOAL_P1 = Color.web("#b9d3f5"); // row 0: where P1 (blue) is heading
    static final Color CELL_GOAL_P2 = Color.web("#f5bdbd"); // row 8: where P2 (red) is heading
    static final Color WALL = Color.web("#c9822b");
    static final Color WALL_EDGE = Color.web("#7a4a12");
    static final Color OK = Color.web("#3fbf6f");
    static final Color BAD = Color.web("#e04b4b");
    static final Color HIGHLIGHT = Color.web("#3fbf6f");
    static final Color TEXT = Color.web("#f1f3f8");
    static final Color TEXT_DIM = Color.web("#9aa3b8");

    /** Pawn / player color: P1 blue (bottom), P2 red (top). */
    static Color playerColor(int player) {
        return player == 0 ? Color.web("#3b82f6") : Color.web("#ef4444");
    }

    static String css(Color c) {
        return String.format("#%02x%02x%02x",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }

    static final String BUTTON_STYLE =
            "-fx-background-color: #3b4560; -fx-text-fill: #f1f3f8; -fx-font-size: 14px;"
                    + "-fx-background-radius: 8; -fx-padding: 8 16 8 16; -fx-cursor: hand;";
    static final String BUTTON_PRIMARY_STYLE =
            "-fx-background-color: #3fbf6f; -fx-text-fill: #10261a; -fx-font-size: 16px;"
                    + "-fx-font-weight: bold; -fx-background-radius: 10; -fx-padding: 10 28 10 28;"
                    + "-fx-cursor: hand;";

    static Button button(String text) {
        Button b = new Button(text);
        b.setStyle(BUTTON_STYLE);
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    static Button primaryButton(String text) {
        Button b = new Button(text);
        b.setStyle(BUTTON_PRIMARY_STYLE);
        return b;
    }
}
