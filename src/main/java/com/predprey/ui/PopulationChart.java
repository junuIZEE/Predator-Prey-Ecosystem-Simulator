package com.predprey.ui;

import com.predprey.sim.PopulationSnapshot;

import javafx.geometry.Side;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

/**
 * A live {@link LineChart} of rabbit and wolf populations over the most recent
 * {@code WINDOW_SIZE} simulation ticks. Older points are dropped so the chart
 * scrolls and never grows without bound, which keeps both the render cost and
 * the auto-ranging behaviour stable for long runs.
 */
public class PopulationChart {

    private static final int WINDOW_SIZE = 500;

    private final NumberAxis xAxis;
    private final NumberAxis yAxis;
    private final LineChart<Number, Number> chart;
    private final XYChart.Series<Number, Number> rabbitSeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> wolfSeries = new XYChart.Series<>();

    /** Build a fresh chart with empty {@code Rabbits} and {@code Wolves} series. */
    public PopulationChart() {
        xAxis = new NumberAxis();
        xAxis.setLabel("Tick");
        xAxis.setAutoRanging(true);
        xAxis.setForceZeroInRange(false);

        yAxis = new NumberAxis();
        yAxis.setLabel("Population");
        yAxis.setAutoRanging(true);
        yAxis.setForceZeroInRange(true);

        chart = new LineChart<>(xAxis, yAxis);
        chart.getStyleClass().add("population-chart");
        chart.setTitle("Population over time");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(true);
        chart.setLegendSide(Side.BOTTOM);

        rabbitSeries.setName("Rabbits");
        wolfSeries.setName("Wolves");
        chart.getData().add(rabbitSeries);
        chart.getData().add(wolfSeries);
    }

    /** @return the underlying JavaFX node to add into a scene graph. */
    public LineChart<Number, Number> getChart() {
        return chart;
    }

    /**
     * Append the latest snapshot's counts to both series, dropping the oldest
     * data points if the rolling window has been exceeded.
     *
     * @param s the snapshot to record on the chart
     */
    public void append(PopulationSnapshot s) {
        rabbitSeries.getData().add(new XYChart.Data<>(s.getStep(), s.getRabbits()));
        wolfSeries.getData().add(new XYChart.Data<>(s.getStep(), s.getWolves()));
        trim(rabbitSeries);
        trim(wolfSeries);
    }

    private static void trim(XYChart.Series<Number, Number> series) {
        while (series.getData().size() > WINDOW_SIZE) {
            series.getData().remove(0);
        }
    }

    /** Discard every recorded data point. Called when the simulation is reset. */
    public void clear() {
        rabbitSeries.getData().clear();
        wolfSeries.getData().clear();
    }
}
