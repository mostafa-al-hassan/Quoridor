package quoridian.gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/**
 * (Dev C) GUI entry point.
 *
 * <p>Minimal stub so the project compiles and {@code mvn javafx:run} resolves.
 * Dev C builds the real board scene here and wires {@code Game} + {@code IAI}.</p>
 */
public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        Pane root = new Pane();
        primaryStage.setTitle("Quoridor");
        primaryStage.setScene(new Scene(root, 600, 600));
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
