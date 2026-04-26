package com.predprey.ui;

import com.predprey.sim.PopulationSnapshot;
import com.predprey.sim.SimulationParameters;

import javafx.geometry.Side;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * Live line chart of the average heritable trait values, normalised against
 * each trait's starting (default) value so that drift away from 1.0 is
 * directly readable as evolutionary change.
 * <p>
 * Plotting raw values would push series with very different units (vision
 * range ~2, max age ~60) onto wildly different vertical bands and make
 * fractional changes invisible. Normalising every series by its baseline puts
 * all five traits on the same axis and exposes selection pressure as a
 * deviation from the line {@code y = 1}.
 * <p>
 * Like {@link PopulationChart} the chart maintains a rolling window so the
 * X-axis bounds match exactly: stack the two charts in a {@code VBox} and the
 * tick axes line up.
 */
public class TraitEvolutionChart {

    private static final int WINDOW_SIZE = 500;

    private final NumberAxis xAxis;
    private final NumberAxis yAxis;
    private final LineChart<Number, Number> chart;

    private final XYChart.Series<Number, Number> wolfVision = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> wolfRepro = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> wolfAge = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> rabbitRepro = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> rabbitAge = new XYChart.Series<>();

    private double baseWolfVision;
    private double baseWolfRepro;
    private double baseWolfAge;
    private double baseRabbitRepro;
    private double baseRabbitAge;

    /**
     * Build the chart and capture the initial trait-baseline values from
     * {@code params}.
     *
     * @param params the simulation parameters whose default trait values
     *               provide the initial normalisation baseline
     */
    public TraitEvolutionChart(SimulationParameters params) {
        xAxis = new NumberAxis();
        xAxis.setLabel("Tick");
        xAxis.setAutoRanging(true);
        xAxis.setForceZeroInRange(false);

        yAxis = new NumberAxis();
        yAxis.setLabel("Trait / baseline");
        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(false);

        chart = new LineChart<>(xAxis, yAxis);
        chart.getStyleClass().add("trait-chart");
        chart.setTitle("Trait evolution (normalised to baseline)");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(true);
        chart.setLegendSide(Side.BOTTOM);

        // Short names so all five items fit in one horizontal legend row;
        // "W." = wolf, "R." = rabbit.
        wolfVision.setName("W. vision");
        wolfRepro.setName("W. repro");
        wolfAge.setName("W. age");
        rabbitRepro.setName("R. repro");
        rabbitAge.setName("R. age");

        chart.getData().add(wolfVision);
        chart.getData().add(wolfRepro);
        chart.getData().add(wolfAge);
        chart.getData().add(rabbitRepro);
        chart.getData().add(rabbitAge);

        captureBaseline(params);
    }

    /** @return the underlying JavaFX node to add into a scene graph. */
    public LineChart<Number, Number> getChart() {
        return chart;
    }

    /**
     * Snapshot the current default-trait values from {@code params} as the
     * baseline against which subsequent samples are normalised. Should be
     * called whenever the simulation is reset.
     */
    public void captureBaseline(SimulationParameters params) {
        baseWolfVision = safe(params.getWolfVisionRange());
        baseWolfRepro = safe(params.getWolfReproductionThreshold());
        baseWolfAge = safe(params.getWolfMaxAge());
        baseRabbitRepro = safe(params.getRabbitReproductionThreshold());
        baseRabbitAge = safe(params.getRabbitMaxAge());
    }

    /** Append a normalised sample for every series, dropping old points. */
    public void append(PopulationSnapshot s) {
        int x = s.getStep();
        appendIfPositive(wolfVision, x, s.getAvgWolfVision(), baseWolfVision);
        appendIfPositive(wolfRepro, x, s.getAvgWolfReproThreshold(), baseWolfRepro);
        appendIfPositive(wolfAge, x, s.getAvgWolfMaxAge(), baseWolfAge);
        appendIfPositive(rabbitRepro, x, s.getAvgRabbitReproThreshold(), baseRabbitRepro);
        appendIfPositive(rabbitAge, x, s.getAvgRabbitMaxAge(), baseRabbitAge);
    }

    public void clear() {
        wolfVision.getData().clear();
        wolfRepro.getData().clear();
        wolfAge.getData().clear();
        rabbitRepro.getData().clear();
        rabbitAge.getData().clear();
    }

    private static void appendIfPositive(XYChart.Series<Number, Number> series,
                                         int step, double value, double baseline) {
        if (value <= 0.0 || baseline <= 0.0) return; // skip undefined samples (zero population)
        series.getData().add(new XYChart.Data<>(step, value / baseline));
        while (series.getData().size() > WINDOW_SIZE) {
            series.getData().remove(0);
        }
    }

    private static double safe(double v) {
        return v == 0.0 ? 1.0 : v;
    }
}
