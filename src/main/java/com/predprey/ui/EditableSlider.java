package com.predprey.ui;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * A slider with an inline numeric read-out that becomes editable on a
 * double-click. The header row shows the parameter title on the left and the
 * current slider value on the right; double-clicking the value swaps it for a
 * {@link TextField}, and pressing Enter or moving focus elsewhere parses the
 * input, clamps it to the slider's range, and writes it back to the slider.
 * <p>
 * This component is purely presentational; callers attach value-change
 * listeners to the underlying {@link Slider} (exposed via {@link #getSlider()}).
 */
public class EditableSlider {

    /**
     * Functional setter so we don't depend on {@code java.util.function} for an
     * inner type. Invoked whenever the slider value changes.
     */
    public interface DoubleSetter {
        /** @param value the new slider value */
        void accept(double value);
    }

    private final VBox root;
    private final Slider slider;
    private final Label nameLabel;
    private final Label valueLabel;
    private final TextField valueEditor;
    private final String format;

    /**
     * Build a labelled, editable slider.
     *
     * @param name     human-readable parameter name shown on the left of the header
     * @param min      slider minimum (also the lower clamp on edited values)
     * @param max      slider maximum (also the upper clamp on edited values)
     * @param init     initial value; should fall in {@code [min, max]}
     * @param format   {@link String#format} pattern for the value read-out (e.g. {@code "%.2f"} or {@code "%.0f"})
     * @param onChange callback invoked whenever the underlying slider's value changes,
     *                 whether from a drag, a programmatic set, or a direct text edit
     */
    public EditableSlider(String name,
                          double min, double max, double init,
                          String format,
                          DoubleSetter onChange) {
        this.format = format;
        this.slider = new Slider(min, max, init);
        this.nameLabel = new Label(name);
        this.valueLabel = new Label();
        this.valueEditor = new TextField();

        nameLabel.setStyle("-fx-font-size: 11px;");
        valueLabel.getStyleClass().add("value-label");
        valueLabel.textProperty().bind(Bindings.createStringBinding(
                () -> String.format(format, slider.getValue()), slider.valueProperty()));
        valueLabel.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) startEditing();
        });

        valueEditor.setVisible(false);
        valueEditor.setManaged(false);
        valueEditor.setPrefColumnCount(7);
        valueEditor.setOnAction(e -> commitEdit());
        valueEditor.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) commitEdit();
        });
        valueEditor.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) cancelEdit();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(6, nameLabel, spacer, valueLabel, valueEditor);
        header.setAlignment(Pos.CENTER_LEFT);

        slider.valueProperty().addListener((obs, ov, nv) -> onChange.accept(nv.doubleValue()));

        root = new VBox(2, header, slider);
    }

    /** @return the JavaFX node (header row + slider) to mount in a parent layout. */
    public VBox getRoot() { return root; }

    /** @return the underlying {@link Slider}; subscribe to its value property for change events. */
    public Slider getSlider() { return slider; }

    private void startEditing() {
        valueEditor.setText(String.format(format, slider.getValue()));
        valueLabel.setVisible(false);
        valueLabel.setManaged(false);
        valueEditor.setVisible(true);
        valueEditor.setManaged(true);
        valueEditor.requestFocus();
        valueEditor.selectAll();
    }

    private void commitEdit() {
        try {
            double v = Double.parseDouble(valueEditor.getText().trim());
            v = clamp(v, slider.getMin(), slider.getMax());
            slider.setValue(v);
        } catch (NumberFormatException ignored) {
            // leave slider unchanged
        }
        finishEdit();
    }

    private void cancelEdit() {
        finishEdit();
    }

    private void finishEdit() {
        valueEditor.setVisible(false);
        valueEditor.setManaged(false);
        valueLabel.setVisible(true);
        valueLabel.setManaged(true);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
