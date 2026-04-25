package com.predprey.sim;

/**
 * Immutable per-tick statistics record. One snapshot is produced at the end of
 * every simulation step and pushed onto a rolling history list, where the UI
 * line-chart and the CSV exporter both read from it.
 */
public final class PopulationSnapshot {

    private final int step;
    private final int rabbits;
    private final int wolves;
    private final int grassCells;
    private final double avgRabbitReproThreshold;
    private final double avgRabbitMaxAge;
    private final double avgWolfVision;
    private final double avgWolfReproThreshold;
    private final double avgWolfMaxAge;

    /**
     * @param step                    tick number this snapshot represents
     * @param rabbits                 live rabbit count at end of tick
     * @param wolves                  live wolf count at end of tick
     * @param grassCells              cells currently growing grass
     * @param avgRabbitReproThreshold mean rabbit reproduction-energy threshold
     * @param avgRabbitMaxAge         mean rabbit max-age trait
     * @param avgWolfVision           mean wolf vision range
     * @param avgWolfReproThreshold   mean wolf reproduction-energy threshold
     * @param avgWolfMaxAge           mean wolf max-age trait
     */
    public PopulationSnapshot(int step,
                              int rabbits,
                              int wolves,
                              int grassCells,
                              double avgRabbitReproThreshold,
                              double avgRabbitMaxAge,
                              double avgWolfVision,
                              double avgWolfReproThreshold,
                              double avgWolfMaxAge) {
        this.step = step;
        this.rabbits = rabbits;
        this.wolves = wolves;
        this.grassCells = grassCells;
        this.avgRabbitReproThreshold = avgRabbitReproThreshold;
        this.avgRabbitMaxAge = avgRabbitMaxAge;
        this.avgWolfVision = avgWolfVision;
        this.avgWolfReproThreshold = avgWolfReproThreshold;
        this.avgWolfMaxAge = avgWolfMaxAge;
    }

    /** @return the tick number this snapshot was taken at (0 for the initial state). */
    public int getStep() { return step; }

    /** @return number of live rabbits at the end of this tick. */
    public int getRabbits() { return rabbits; }

    /** @return number of live wolves at the end of this tick. */
    public int getWolves() { return wolves; }

    /** @return number of cells currently growing grass. */
    public int getGrassCells() { return grassCells; }

    /** @return average reproduction-energy threshold across all live rabbits, or 0 if extinct. */
    public double getAvgRabbitReproThreshold() { return avgRabbitReproThreshold; }

    /** @return average max-age trait across all live rabbits, or 0 if extinct. */
    public double getAvgRabbitMaxAge() { return avgRabbitMaxAge; }

    /** @return average vision range across all live wolves, or 0 if extinct. */
    public double getAvgWolfVision() { return avgWolfVision; }

    /** @return average reproduction-energy threshold across all live wolves, or 0 if extinct. */
    public double getAvgWolfReproThreshold() { return avgWolfReproThreshold; }

    /** @return average max-age trait across all live wolves, or 0 if extinct. */
    public double getAvgWolfMaxAge() { return avgWolfMaxAge; }
}
