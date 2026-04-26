package com.predprey.ui;

import com.predprey.sim.CsvExporter;
import com.predprey.sim.PopulationSnapshot;
import com.predprey.sim.Simulation;

import javafx.scene.canvas.Canvas;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;

/**
 * Top-level scene assembly. Owns the {@link Simulation}, the {@link SimulationLoop},
 * and every UI component, and wires the buttons to the loop and the export flow.
 * <p>
 * Layout:
 * <pre>
 *  ┌─────────────────────────┬───────────────────┐
 *  │                         │  Population chart │
 *  │                         │                   │
 *  │     Grid (Canvas)       ├───────────────────┤
 *  │                         │  Trait evolution  │
 *  │                         ├───────────────────┤
 *  │                         │  Control panel    │
 *  └─────────────────────────┴───────────────────┘
 * </pre>
 * The two charts share the X-axis units (simulation tick) and are stacked in a
 * {@code VBox} so the time axes line up vertically.
 */
public class MainView {

    private final Simulation simulation;
    private final SimulationLoop loop;
    private final GridRenderer renderer;
    private final PopulationChart populationChart;
    private final TraitEvolutionChart traitChart;
    private final ControlPanel controlPanel;
    private final SplitPane root;
    private final Pane canvasHolder;
    private final Canvas canvas;

    /**
     * Construct the full scene graph for the supplied {@code simulation},
     * wire all buttons, and seed the chart and stat cards with the initial
     * snapshot. Does not start the loop — the user must click "Start".
     *
     * @param simulation the simulation to drive and visualise
     */
    public MainView(Simulation simulation) {
        this.simulation = simulation;
        this.canvas = new Canvas(800, 800);
        this.canvasHolder = new Pane(canvas);
        canvasHolder.getStyleClass().add("canvas-holder");
        canvas.widthProperty().bind(canvasHolder.widthProperty());
        canvas.heightProperty().bind(canvasHolder.heightProperty());

        // Build the renderer before attaching the resize listeners so the
        // listener bodies cannot dereference a null `renderer` field.
        this.renderer = new GridRenderer(canvas);
        canvas.widthProperty().addListener((o, ov, nv) -> renderer.render(simulation.getWorld()));
        canvas.heightProperty().addListener((o, ov, nv) -> renderer.render(simulation.getWorld()));
        this.populationChart = new PopulationChart();
        this.traitChart = new TraitEvolutionChart(simulation.getParameters());
        this.controlPanel = new ControlPanel(simulation.getParameters());
        this.loop = new SimulationLoop(simulation, this::onTick);

        ScrollPane controlScroll = wrapInScroll(controlPanel.getRoot());
        // Charts need enough vertical room to show the legend below the plot,
        // so give them a generous minimum and let them grow with the window.
        populationChart.getChart().setMinHeight(220);
        traitChart.getChart().setMinHeight(220);
        VBox rightColumn = new VBox(8,
                populationChart.getChart(),
                traitChart.getChart(),
                controlScroll);
        VBox.setVgrow(populationChart.getChart(), Priority.ALWAYS);
        VBox.setVgrow(traitChart.getChart(), Priority.ALWAYS);
        VBox.setVgrow(controlScroll, Priority.SOMETIMES);
        rightColumn.setStyle("-fx-padding: 8;");

        root = new SplitPane();
        root.getItems().addAll(canvasHolder, rightColumn);
        root.setDividerPositions(0.58);
        SplitPane.setResizableWithParent((Region) rightColumn, true);

        wireButtons();

        PopulationSnapshot initial = simulation.getLatestSnapshot();
        if (initial != null) {
            populationChart.append(initial);
            traitChart.append(initial);
        }
        updateStatus();
        renderer.render(simulation.getWorld());
    }

    /** @return the top-level node to mount in a {@link javafx.scene.Scene}. */
    public SplitPane getRoot() {
        return root;
    }

    private void wireButtons() {
        controlPanel.getStartPauseButton().setOnAction(e -> {
            if (loop.isRunning()) {
                loop.pause();
                controlPanel.getStartPauseButton().setText("Start");
            } else {
                loop.start();
                controlPanel.getStartPauseButton().setText("Pause");
            }
        });

        controlPanel.getStepButton().setOnAction(e -> {
            if (!loop.isRunning()) {
                loop.stepOnce();
            }
        });

        controlPanel.getResetButton().setOnAction(e -> {
            loop.pause();
            controlPanel.getStartPauseButton().setText("Start");
            simulation.setSeed(System.currentTimeMillis());
            simulation.reset();
            populationChart.clear();
            traitChart.clear();
            traitChart.captureBaseline(simulation.getParameters());
            PopulationSnapshot s = simulation.getLatestSnapshot();
            if (s != null) {
                populationChart.append(s);
                traitChart.append(s);
            }
            updateStatus();
            renderer.render(simulation.getWorld());
        });

        controlPanel.getExportButton().setOnAction(e -> exportCsv());
    }

    private void onTick() {
        renderer.render(simulation.getWorld());
        PopulationSnapshot s = simulation.getLatestSnapshot();
        if (s != null) {
            populationChart.append(s);
            traitChart.append(s);
        }
        updateStatus();
    }

    private void updateStatus() {
        controlPanel.updateStats(simulation.getLatestSnapshot());
    }

    private void exportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export simulation history to CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV files", "*.csv"));
        chooser.setInitialFileName("simulation_" + System.currentTimeMillis() + ".csv");
        Window owner = root.getScene() != null ? root.getScene().getWindow() : null;
        File file = chooser.showSaveDialog(owner);
        if (file == null) return;
        try {
            CsvExporter.export(simulation.getHistory(), file);
            new Alert(AlertType.INFORMATION,
                    "Wrote " + simulation.getHistory().size() + " rows to:\n" + file.getAbsolutePath()).showAndWait();
        } catch (IOException ex) {
            new Alert(AlertType.ERROR, "Failed to export: " + ex.getMessage()).showAndWait();
        }
    }

    private static ScrollPane wrapInScroll(VBox content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }
}
