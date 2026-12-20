package quoridian.gui;

import java.util.function.Consumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;

import quoridian.ai.AILevel;

/** (Dev C) Main menu: choose the game mode, the AI level and which side you play. */
final class MenuView extends VBox {

    MenuView(Consumer<GameConfig> onStart) {
        super(14);
        setAlignment(Pos.CENTER);
        setPadding(new Insets(30));
        setStyle("-fx-background-color: " + Theme.css(Theme.WINDOW_BG) + ";");

        Label title = new Label("QUORIDOR");
        title.setTextFill(Theme.TEXT);
        title.setStyle("-fx-font-size: 46px; -fx-font-weight: bold;");
        Label subtitle = new Label("9x9 board \u2022 10 walls each \u2022 first to the opposite side wins");
        subtitle.setTextFill(Theme.TEXT_DIM);

        // ---- mode
        ToggleGroup modeGroup = new ToggleGroup();
        RadioButton hvh = radio("Human vs Human (same computer)", modeGroup);
        RadioButton hvc = radio("Human vs Computer", modeGroup);
        hvc.setSelected(true);

        // ---- AI level
        ToggleGroup levelGroup = new ToggleGroup();
        RadioButton easy = radio("Easy - shortest-path greedy", levelGroup);
        RadioButton medium = radio("Medium - minimax, depth 3", levelGroup);
        RadioButton hard = radio("Hard - alpha-beta + iterative deepening (2 s)", levelGroup);
        medium.setSelected(true);

        // ---- side
        ToggleGroup sideGroup = new ToggleGroup();
        RadioButton first = radio("First (blue, bottom)", sideGroup);
        RadioButton second = radio("Second (red, top)", sideGroup);
        first.setSelected(true);

        VBox levelBox = section("AI level", easy, medium, hard);
        VBox sideBox = section("You play", first, second);

        // Level and side only matter against the computer.
        Runnable sync = () -> {
            boolean vsAi = hvc.isSelected();
            levelBox.setDisable(!vsAi);
            sideBox.setDisable(!vsAi);
        };
        modeGroup.selectedToggleProperty().addListener((o, a, b) -> sync.run());
        sync.run();

        var start = Theme.primaryButton("Start Game");
        start.setOnAction(e -> {
            if (hvh.isSelected()) {
                onStart.accept(GameConfig.humanVsHuman());
                return;
            }
            AILevel level = easy.isSelected() ? AILevel.EASY : hard.isSelected() ? AILevel.HARD : AILevel.MEDIUM;
            onStart.accept(GameConfig.humanVsComputer(level, first.isSelected() ? 0 : 1));
        });

        getChildren().addAll(title, subtitle, section("Game mode", hvh, hvc), levelBox, sideBox, start);
    }

    private static RadioButton radio(String text, ToggleGroup group) {
        RadioButton rb = new RadioButton(text);
        rb.setToggleGroup(group);
        rb.setTextFill(Theme.TEXT);
        rb.setStyle("-fx-font-size: 14px;");
        return rb;
    }

    private static VBox section(String heading, RadioButton... options) {
        Label h = new Label(heading);
        h.setTextFill(Theme.TEXT_DIM);
        h.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
        VBox box = new VBox(6);
        box.getChildren().add(h);
        box.getChildren().addAll(options);
        box.setMaxWidth(380);
        box.setPadding(new Insets(10, 16, 10, 16));
        box.setStyle("-fx-background-color: " + Theme.css(Theme.PANEL_BG) + "; -fx-background-radius: 10;");
        return box;
    }
}
