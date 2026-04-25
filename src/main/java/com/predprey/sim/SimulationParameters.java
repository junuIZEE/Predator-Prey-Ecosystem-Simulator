package com.predprey.sim;

import com.predprey.model.Traits;

/**
 * Mutable bundle of tunable simulation parameters.
 * <p>
 * Holds initial population sizes, energy economy values, reproduction costs,
 * trait baselines, and the mutation rate. Centralising these here keeps the
 * model classes free of magic numbers and makes the UI parameter sliders
 * trivially easy to wire up.
 * <p>
 * Setters are unsynchronised; callers may freely write between simulation
 * ticks (the UI does this every time a slider moves) but should not write
 * concurrently from multiple threads.
 */
public class SimulationParameters {

    // ---- Grid ---------------------------------------------------------
    private int gridWidth = 80;
    private int gridHeight = 80;

    // ---- Initial populations ------------------------------------------
    private int initialRabbits = 200;
    private int initialWolves = 40;
    private double initialGrassCoverage = 0.5;

    // ---- Grass --------------------------------------------------------
    /** Probability per tick that a bare cell regrows grass. */
    private double grassRegrowthRate = 0.05;

    // ---- Rabbit economy ----------------------------------------------
    private double rabbitInitialEnergy = 10.0;
    private double rabbitEnergyPerStep = 0.6;
    private double rabbitEnergyFromGrass = 5.0;
    private double rabbitReproductionThreshold = 12.0;
    private double rabbitMaxAge = 50;

    // ---- Wolf economy -------------------------------------------------
    private double wolfInitialEnergy = 20.0;
    private double wolfEnergyPerStep = 2.5;
    private double wolfEnergyFromRabbit = 7.0;
    private double wolfReproductionThreshold = 45.0;
    private double wolfVisionRange = 2.0;
    private double wolfMaxAge = 60;

    // ---- Genetics -----------------------------------------------------
    /** Fractional jitter applied to each trait when an offspring inherits it. */
    private double mutationRate = 0.05;

    // ---- Simulation pacing -------------------------------------------
    /** Target number of simulation ticks per second of wall-clock time. */
    private double ticksPerSecond = 15.0;

    /**
     * @return a freshly built {@link Traits} instance for newly spawned
     *         rabbits, using the current default rabbit thresholds.
     */
    public Traits defaultRabbitTraits() {
        return new Traits(0.0, rabbitReproductionThreshold, rabbitMaxAge);
    }

    /**
     * @return a freshly built {@link Traits} instance for newly spawned wolves,
     *         using the current default wolf vision, reproduction threshold,
     *         and max age.
     */
    public Traits defaultWolfTraits() {
        return new Traits(wolfVisionRange, wolfReproductionThreshold, wolfMaxAge);
    }

    // ---- Getters / setters --------------------------------------------

    /** @return grid width in cells. */
    public int getGridWidth() { return gridWidth; }
    /** @param v new grid width in cells. */
    public void setGridWidth(int v) { gridWidth = v; }

    /** @return grid height in cells. */
    public int getGridHeight() { return gridHeight; }
    /** @param v new grid height in cells. */
    public void setGridHeight(int v) { gridHeight = v; }

    /** @return number of rabbits to spawn at world reset. */
    public int getInitialRabbits() { return initialRabbits; }
    /** @param v new initial rabbit count (applied on the next reset). */
    public void setInitialRabbits(int v) { initialRabbits = v; }

    /** @return number of wolves to spawn at world reset. */
    public int getInitialWolves() { return initialWolves; }
    /** @param v new initial wolf count (applied on the next reset). */
    public void setInitialWolves(int v) { initialWolves = v; }

    /** @return fraction of cells that start with grass at world reset (0–1). */
    public double getInitialGrassCoverage() { return initialGrassCoverage; }
    /** @param v new initial grass-coverage fraction (0–1, applied on the next reset). */
    public void setInitialGrassCoverage(double v) { initialGrassCoverage = v; }

    /** @return per-tick probability that a bare cell regrows grass. */
    public double getGrassRegrowthRate() { return grassRegrowthRate; }
    /** @param v new per-tick grass-regrowth probability (takes effect immediately). */
    public void setGrassRegrowthRate(double v) { grassRegrowthRate = v; }

    /** @return starting energy for newly spawned rabbits. */
    public double getRabbitInitialEnergy() { return rabbitInitialEnergy; }
    /** @param v new starting energy for spawned rabbits (applied on the next reset). */
    public void setRabbitInitialEnergy(double v) { rabbitInitialEnergy = v; }

    /** @return energy a rabbit pays per simulation tick just to exist. */
    public double getRabbitEnergyPerStep() { return rabbitEnergyPerStep; }
    /** @param v new per-step rabbit energy cost. */
    public void setRabbitEnergyPerStep(double v) { rabbitEnergyPerStep = v; }

    /** @return energy a rabbit gains from eating one grass cell. */
    public double getRabbitEnergyFromGrass() { return rabbitEnergyFromGrass; }
    /** @param v new energy gained per grass meal. */
    public void setRabbitEnergyFromGrass(double v) { rabbitEnergyFromGrass = v; }

    /** @return default reproduction-energy threshold baked into newly spawned rabbits. */
    public double getRabbitReproductionThreshold() { return rabbitReproductionThreshold; }
    /** @param v new default reproduction threshold (applied on next reset; existing rabbits keep their inherited values). */
    public void setRabbitReproductionThreshold(double v) { rabbitReproductionThreshold = v; }

    /** @return default max-age trait baked into newly spawned rabbits. */
    public double getRabbitMaxAge() { return rabbitMaxAge; }
    /** @param v new default max age. */
    public void setRabbitMaxAge(double v) { rabbitMaxAge = v; }

    /** @return starting energy for newly spawned wolves. */
    public double getWolfInitialEnergy() { return wolfInitialEnergy; }
    /** @param v new starting energy for spawned wolves. */
    public void setWolfInitialEnergy(double v) { wolfInitialEnergy = v; }

    /** @return energy a wolf pays per simulation tick. Higher than a rabbit's because wolves are bigger. */
    public double getWolfEnergyPerStep() { return wolfEnergyPerStep; }
    /** @param v new per-step wolf energy cost. */
    public void setWolfEnergyPerStep(double v) { wolfEnergyPerStep = v; }

    /** @return energy a wolf gains from eating one rabbit. */
    public double getWolfEnergyFromRabbit() { return wolfEnergyFromRabbit; }
    /** @param v new energy gained per rabbit kill. */
    public void setWolfEnergyFromRabbit(double v) { wolfEnergyFromRabbit = v; }

    /** @return default reproduction-energy threshold baked into newly spawned wolves. */
    public double getWolfReproductionThreshold() { return wolfReproductionThreshold; }
    /** @param v new default wolf reproduction threshold. */
    public void setWolfReproductionThreshold(double v) { wolfReproductionThreshold = v; }

    /** @return default vision range (Chebyshev distance, in cells) for newly spawned wolves. */
    public double getWolfVisionRange() { return wolfVisionRange; }
    /** @param v new default wolf vision range. */
    public void setWolfVisionRange(double v) { wolfVisionRange = v; }

    /** @return default max-age trait baked into newly spawned wolves. */
    public double getWolfMaxAge() { return wolfMaxAge; }
    /** @param v new default wolf max age. */
    public void setWolfMaxAge(double v) { wolfMaxAge = v; }

    /** @return fractional jitter (e.g. 0.05 = ±5%) applied to each trait at birth. */
    public double getMutationRate() { return mutationRate; }
    /** @param v new mutation rate (0 = perfect inheritance, 1 = total randomisation). */
    public void setMutationRate(double v) { mutationRate = v; }

    /** @return target simulation ticks per second of wall-clock time. */
    public double getTicksPerSecond() { return ticksPerSecond; }
    /** @param v new target ticks/sec; the UI loop reads this on every frame. */
    public void setTicksPerSecond(double v) { ticksPerSecond = v; }
}
