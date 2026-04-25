package com.predprey.sim;

import com.predprey.model.Animal;
import com.predprey.model.Cell;
import com.predprey.model.Grid;
import com.predprey.model.Rabbit;
import com.predprey.model.Species;
import com.predprey.model.Wolf;
import com.predprey.model.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Drives the simulation: builds a {@link World}, advances it one tick at a time,
 * regrows grass, and produces a rolling history of {@link PopulationSnapshot}s.
 * <p>
 * The simulation is fully decoupled from any UI concern: it does not call into
 * JavaFX or do any rendering. The UI reads {@link #getWorld()} and
 * {@link #getHistory()} after each step.
 */
public class Simulation {

    private SimulationParameters parameters;
    private World world;
    private int currentStep;
    private final List<PopulationSnapshot> history = new ArrayList<>();
    private long seed;

    public Simulation(SimulationParameters parameters, long seed) {
        this.parameters = parameters;
        this.seed = seed;
        reset();
    }

    /**
     * Tear down the current world and start a fresh one with the same seed and
     * the (possibly externally edited) {@link SimulationParameters}.
     */
    public void reset() {
        this.world = new World(parameters, seed);
        this.currentStep = 0;
        this.history.clear();
        seedGrass();
        spawnInitialAnimals();
        recordSnapshot();
    }

    /** Replace the seed used for the next reset (does not mutate the running world). */
    public void setSeed(long seed) {
        this.seed = seed;
    }

    public long getSeed() {
        return seed;
    }

    public SimulationParameters getParameters() { return parameters; }
    public World getWorld() { return world; }
    public int getCurrentStep() { return currentStep; }
    public List<PopulationSnapshot> getHistory() { return history; }

    public PopulationSnapshot getLatestSnapshot() {
        return history.isEmpty() ? null : history.get(history.size() - 1);
    }

    /**
     * Advance the simulation by exactly one tick.
     */
    public void step() {
        // Snapshot the live animals so newborns scheduled mid-tick do not act
        // on this same tick, and so iteration order does not bias the outcome.
        List<Animal> snapshot = new ArrayList<>(world.getAnimals());
        Collections.shuffle(snapshot, world.getRandom());

        for (Animal a : snapshot) {
            if (a.isAlive()) {
                a.act(world);
            }
        }
        world.commitTick();
        regrowGrass();

        currentStep++;
        recordSnapshot();
    }

    // ---- Helpers ---------------------------------------------------

    private void seedGrass() {
        Grid g = world.getGrid();
        Random r = world.getRandom();
        double coverage = parameters.getInitialGrassCoverage();
        for (int x = 0; x < g.getWidth(); x++) {
            for (int y = 0; y < g.getHeight(); y++) {
                g.getCell(x, y).setGrass(r.nextDouble() < coverage);
            }
        }
    }

    private void spawnInitialAnimals() {
        Grid g = world.getGrid();
        Random r = world.getRandom();
        int total = g.getWidth() * g.getHeight();

        // Build a shuffled list of all cell coordinates so we never collide.
        List<int[]> coords = new ArrayList<>(total);
        for (int x = 0; x < g.getWidth(); x++) {
            for (int y = 0; y < g.getHeight(); y++) {
                coords.add(new int[]{x, y});
            }
        }
        Collections.shuffle(coords, r);

        int idx = 0;
        int rabbits = Math.min(parameters.getInitialRabbits(), total);
        for (int i = 0; i < rabbits && idx < coords.size(); i++, idx++) {
            int[] c = coords.get(idx);
            Rabbit rabbit = new Rabbit(c[0], c[1],
                    parameters.getRabbitInitialEnergy(),
                    parameters.defaultRabbitTraits());
            world.placeAnimal(rabbit);
        }
        int wolves = Math.min(parameters.getInitialWolves(), total - rabbits);
        for (int i = 0; i < wolves && idx < coords.size(); i++, idx++) {
            int[] c = coords.get(idx);
            Wolf wolf = new Wolf(c[0], c[1],
                    parameters.getWolfInitialEnergy(),
                    parameters.defaultWolfTraits());
            world.placeAnimal(wolf);
        }
    }

    private void regrowGrass() {
        Grid g = world.getGrid();
        Random r = world.getRandom();
        double rate = parameters.getGrassRegrowthRate();
        for (int x = 0; x < g.getWidth(); x++) {
            for (int y = 0; y < g.getHeight(); y++) {
                Cell c = g.getCell(x, y);
                if (!c.hasGrass() && r.nextDouble() < rate) {
                    c.setGrass(true);
                }
            }
        }
    }

    private void recordSnapshot() {
        int rabbits = 0, wolves = 0, grassCells = 0;
        double sumRabbitRepro = 0, sumRabbitAge = 0;
        double sumWolfVision = 0, sumWolfRepro = 0, sumWolfAge = 0;

        for (Animal a : world.getAnimals()) {
            if (a.getSpecies() == Species.RABBIT) {
                rabbits++;
                sumRabbitRepro += a.getTraits().getReproductionThreshold();
                sumRabbitAge += a.getTraits().getMaxAge();
            } else {
                wolves++;
                sumWolfVision += a.getTraits().getVisionRange();
                sumWolfRepro += a.getTraits().getReproductionThreshold();
                sumWolfAge += a.getTraits().getMaxAge();
            }
        }

        Grid g = world.getGrid();
        for (int x = 0; x < g.getWidth(); x++) {
            for (int y = 0; y < g.getHeight(); y++) {
                if (g.getCell(x, y).hasGrass()) grassCells++;
            }
        }

        history.add(new PopulationSnapshot(
                currentStep,
                rabbits,
                wolves,
                grassCells,
                rabbits == 0 ? 0 : sumRabbitRepro / rabbits,
                rabbits == 0 ? 0 : sumRabbitAge / rabbits,
                wolves == 0 ? 0 : sumWolfVision / wolves,
                wolves == 0 ? 0 : sumWolfRepro / wolves,
                wolves == 0 ? 0 : sumWolfAge / wolves
        ));
    }
}
