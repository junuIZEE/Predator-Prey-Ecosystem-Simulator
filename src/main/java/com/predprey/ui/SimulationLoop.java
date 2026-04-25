package com.predprey.ui;

import com.predprey.sim.Simulation;

import javafx.animation.AnimationTimer;

/**
 * Wraps a JavaFX {@link AnimationTimer} so the simulation advances at the
 * configured ticks-per-second rate independent of the display's refresh rate.
 * <p>
 * Each frame the loop checks how much wall-clock time has elapsed since the
 * previous tick. If at least {@code 1 / ticksPerSecond} seconds have passed it
 * advances the simulation one step and invokes {@link #onTick} so the UI can
 * repaint. Several ticks may be packed into a single frame if the user has
 * cranked up the speed slider, but a {@code MAX_TICKS_PER_FRAME} cap keeps the
 * UI responsive.
 */
public class SimulationLoop {

    private static final int MAX_TICKS_PER_FRAME = 8;

    private final Simulation simulation;
    private final Runnable onTick;
    private final AnimationTimer timer;
    private boolean running = false;
    private long lastTickNanos = 0;

    public SimulationLoop(Simulation simulation, Runnable onTick) {
        this.simulation = simulation;
        this.onTick = onTick;
        this.timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                pump(now);
            }
        };
    }

    public boolean isRunning() {
        return running;
    }

    public void start() {
        if (running) return;
        running = true;
        lastTickNanos = 0; // re-anchor on first frame
        timer.start();
    }

    public void pause() {
        running = false;
        timer.stop();
    }

    /**
     * Manually step the simulation exactly once and notify the UI. Useful when
     * the loop is paused and the user clicks the "Step" button.
     */
    public void stepOnce() {
        simulation.step();
        onTick.run();
    }

    private void pump(long now) {
        double tps = Math.max(0.1, simulation.getParameters().getTicksPerSecond());
        long interval = (long) (1_000_000_000L / tps);
        if (lastTickNanos == 0) {
            lastTickNanos = now;
            onTick.run();
            return;
        }

        int ticksThisFrame = 0;
        while (now - lastTickNanos >= interval && ticksThisFrame < MAX_TICKS_PER_FRAME) {
            simulation.step();
            lastTickNanos += interval;
            ticksThisFrame++;
        }
        // If we're behind by more than the cap, fast-forward the clock so we
        // don't spiral after a hiccup.
        if (now - lastTickNanos > interval * MAX_TICKS_PER_FRAME) {
            lastTickNanos = now;
        }
        if (ticksThisFrame > 0) {
            onTick.run();
        }
    }
}
