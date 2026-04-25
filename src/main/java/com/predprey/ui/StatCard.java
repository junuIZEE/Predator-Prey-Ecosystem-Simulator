package com.predprey.ui;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Small fixed-size readout: a static title above a dynamic numeric value.
 * Used to build the 2-column grids of population and trait statistics in the
 * control panel.
 */
public class StatCard {

    private final VBox root;
    private final Label valueLabel;

    public StatCard(String title) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        valueLabel = new Label("--");
        valueLabel.getStyleClass().add("stat-value");
        root = new VBox(2, titleLabel, valueLabel);
        root.getStyleClass().add("stat-card");
        root.setMaxWidth(Double.MAX_VALUE);
    }

    public VBox getRoot() {
        return root;
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }
}
