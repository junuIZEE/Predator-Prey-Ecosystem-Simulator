package com.predprey;

import com.predprey.sim.Simulation;
import com.predprey.sim.SimulationParameters;
import com.predprey.ui.MainView;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX entry point.
 * <p>
 * Builds the default {@link SimulationParameters}, instantiates a
 * {@link Simulation} seeded with the current wall-clock time, hands it to a
 * {@link MainView}, and shows the stage. All other behaviour is wired through
 * {@link MainView}'s buttons.
 */
public class App extends Application {

    @Override
    public void start(Stage stage) {
        SimulationParameters parameters = new SimulationParameters();
        Simulation simulation = new Simulation(parameters, System.currentTimeMillis());
        MainView view = new MainView(simulation);

        Scene scene = new Scene(view.getRoot(), 1280, 820);
        scene.getStylesheets().add(getClass().getResource("/com/predprey/ui/dark.css").toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Predator-Prey Ecosystem Simulator");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
