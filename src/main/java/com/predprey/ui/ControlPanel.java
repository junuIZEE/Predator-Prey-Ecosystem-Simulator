package com.predprey.ui;

import com.predprey.sim.PopulationSnapshot;
import com.predprey.sim.SimulationParameters;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The right-hand control sidebar: action buttons, two grids of {@link StatCard}s
 * (one for population, one for trait averages), and a column of
 * {@link EditableSlider}s wired into the {@link SimulationParameters}. Each
 * slider's current value is shown next to its title and may be edited directly
 * by double-clicking it.
 * <p>
 * The control panel is intentionally a passive view: it exposes JavaFX nodes
 * (buttons, sliders, an {@code updateStats} hook) for {@link MainView} to wire
 * callbacks onto. It does not know about the simulation directly.
 */
public class ControlPanel {

    private final VBox root;
    private final Button startPauseButton = new Button("Start");
    private final Button stepButton = new Button("Step");
    private final Button resetButton = new Button("Reset");
    private final Button exportButton = new Button("Export CSV");

    // Population stat cards
    private final StatCard tickCard = new StatCard("TICK");
    private final StatCard grassCard = new StatCard("GRASS CELLS");
    private final StatCard rabbitsCard = new StatCard("RABBITS");
    private final StatCard wolvesCard = new StatCard("WOLVES");

    // Trait-average stat cards
    private final StatCard rabbitReproCard = new StatCard("R. REPRO");
    private final StatCard rabbitAgeCard = new StatCard("R. MAX AGE");
    private final StatCard wolfVisionCard = new StatCard("W. VISION");
    private final StatCard wolfReproCard = new StatCard("W. REPRO");
    private final StatCard wolfAgeCard = new StatCard("W. MAX AGE");

    /**
     * Build the sidebar wired against the supplied parameters object. Slider
     * value-changed listeners write back into {@code params} immediately so
     * the simulation picks them up on the next tick (or, for "Initial
     * conditions" sliders, on the next reset).
     *
     * @param params live parameter bundle to mutate
     */
    public ControlPanel(SimulationParameters params) {
        EditableSlider speed = new EditableSlider("Speed (ticks/s)",
                1, 144, params.getTicksPerSecond(), "%.1f",
                params::setTicksPerSecond);
        EditableSlider gridSize = new EditableSlider("Grid size (cells per side)",
                20, 5000, params.getGridWidth(), "%.0f",
                v -> { int n = (int) Math.round(v); params.setGridWidth(n); params.setGridHeight(n); });
        EditableSlider initialRabbits = new EditableSlider("Initial rabbits",
                0, 200000, params.getInitialRabbits(), "%.0f",
                v -> params.setInitialRabbits((int) Math.round(v)));
        EditableSlider initialWolves = new EditableSlider("Initial wolves",
                0, 50000, params.getInitialWolves(), "%.0f",
                v -> params.setInitialWolves((int) Math.round(v)));
        EditableSlider grassRegrowth = new EditableSlider("Grass regrowth rate",
                0.0, 0.20, params.getGrassRegrowthRate(), "%.3f",
                params::setGrassRegrowthRate);
        EditableSlider mutationRate = new EditableSlider("Mutation rate (jitter ratio)",
                0.0, 0.20, params.getMutationRate(), "%.3f",
                params::setMutationRate);
        EditableSlider wolfVision = new EditableSlider("Default wolf vision (cells)",
                1, 10, params.getWolfVisionRange(), "%.2f",
                params::setWolfVisionRange);
        EditableSlider rabbitRepro = new EditableSlider("Default rabbit repro. threshold",
                5, 60, params.getRabbitReproductionThreshold(), "%.2f",
                params::setRabbitReproductionThreshold);
        EditableSlider wolfRepro = new EditableSlider("Default wolf repro. threshold",
                10, 120, params.getWolfReproductionThreshold(), "%.2f",
                params::setWolfReproductionThreshold);

        startPauseButton.setMaxWidth(Double.MAX_VALUE);
        stepButton.setMaxWidth(Double.MAX_VALUE);
        resetButton.setMaxWidth(Double.MAX_VALUE);
        exportButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(startPauseButton, Priority.ALWAYS);
        HBox.setHgrow(stepButton, Priority.ALWAYS);
        HBox.setHgrow(resetButton, Priority.ALWAYS);
        HBox.setHgrow(exportButton, Priority.ALWAYS);

        HBox row1 = new HBox(8, startPauseButton, stepButton);
        HBox row2 = new HBox(8, resetButton, exportButton);

        GridPane populationGrid = twoColumnGrid();
        populationGrid.add(tickCard.getRoot(), 0, 0);
        populationGrid.add(grassCard.getRoot(), 1, 0);
        populationGrid.add(rabbitsCard.getRoot(), 0, 1);
        populationGrid.add(wolvesCard.getRoot(), 1, 1);

        GridPane traitGrid = twoColumnGrid();
        traitGrid.add(rabbitReproCard.getRoot(), 0, 0);
        traitGrid.add(rabbitAgeCard.getRoot(), 1, 0);
        traitGrid.add(wolfVisionCard.getRoot(), 0, 1);
        traitGrid.add(wolfReproCard.getRoot(), 1, 1);
        traitGrid.add(wolfAgeCard.getRoot(), 0, 2);

        root = new VBox(10,
                row1,
                row2,
                separator(),
                sectionLabel("Population"),
                populationGrid,
                sectionLabel("Trait averages"),
                traitGrid,
                separator(),
                sectionLabel("Pacing"),
                speed.getRoot(),
                separator(),
                sectionLabel("Live parameters"),
                grassRegrowth.getRoot(),
                mutationRate.getRoot(),
                rabbitRepro.getRoot(),
                wolfRepro.getRoot(),
                wolfVision.getRoot(),
                separator(),
                sectionLabel("Initial conditions (apply on Reset)"),
                gridSize.getRoot(),
                initialRabbits.getRoot(),
                initialWolves.getRoot()
        );
        root.setPadding(new Insets(12));
        root.setPrefWidth(310);
        root.setAlignment(Pos.TOP_LEFT);
    }

    /** @return the root JavaFX node to mount in a parent layout. */
    public VBox getRoot() { return root; }

    /** @return the Start/Pause toggle button. {@link MainView} hooks its action. */
    public Button getStartPauseButton() { return startPauseButton; }

    /** @return the Step button (advance one tick while paused). */
    public Button getStepButton() { return stepButton; }

    /** @return the Reset button (rebuild the world with the current parameters). */
    public Button getResetButton() { return resetButton; }

    /** @return the Export-CSV button (write the simulation history to a file). */
    public Button getExportButton() { return exportButton; }

    /**
     * Refresh every stat card from the latest snapshot. Pass {@code null} to
     * blank the cards (e.g. before the first tick has been recorded).
     */
    public void updateStats(PopulationSnapshot s) {
        if (s == null) {
            tickCard.setValue("--");
            grassCard.setValue("--");
            rabbitsCard.setValue("--");
            wolvesCard.setValue("--");
            rabbitReproCard.setValue("--");
            rabbitAgeCard.setValue("--");
            wolfVisionCard.setValue("--");
            wolfReproCard.setValue("--");
            wolfAgeCard.setValue("--");
            return;
        }
        tickCard.setValue(String.valueOf(s.getStep()));
        grassCard.setValue(String.valueOf(s.getGrassCells()));
        rabbitsCard.setValue(String.valueOf(s.getRabbits()));
        wolvesCard.setValue(String.valueOf(s.getWolves()));
        rabbitReproCard.setValue(formatTrait(s.getAvgRabbitReproThreshold(), s.getRabbits()));
        rabbitAgeCard.setValue(formatTrait(s.getAvgRabbitMaxAge(), s.getRabbits()));
        wolfVisionCard.setValue(formatTrait(s.getAvgWolfVision(), s.getWolves()));
        wolfReproCard.setValue(formatTrait(s.getAvgWolfReproThreshold(), s.getWolves()));
        wolfAgeCard.setValue(formatTrait(s.getAvgWolfMaxAge(), s.getWolves()));
    }

    private static String formatTrait(double avg, int populationCount) {
        if (populationCount == 0) return "--";
        return String.format("%.2f", avg);
    }

    private static GridPane twoColumnGrid() {
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        ColumnConstraints col = new ColumnConstraints();
        col.setPercentWidth(50);
        col.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(col, col);
        return g;
    }

    private static Label sectionLabel(String s) {
        Label l = new Label(s);
        l.getStyleClass().add("section-header");
        return l;
    }

    private static Separator separator() {
        return new Separator();
    }
}
