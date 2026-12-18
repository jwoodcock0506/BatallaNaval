package com.example.batallanaval;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * JavaFX application: loads the view (FXML) and shows the main window.
 */
public class HelloApplication extends Application {

    /**
     * Loads the FXML view, shows the window and then lets the controller
     * check whether there is a saved game to continue.
     *
     * @param stage primary stage
     * @throws IOException if the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 1000, 520);
        stage.setTitle("Battleship");
        stage.setScene(scene);
        stage.show();

        HelloController controller = loader.getController();
        controller.onShown();
    }
}
