package com.predprey.model;

import com.predprey.sim.SimulationParameters;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;


/**
 * High-level facade through which {@link Animal}s interact with the simulated
 * environment. Owns the {@link Grid}, the master list of live animals, the
 * shared {@link Random} source, and the {@link SimulationParameters}.
 * <p>
 * Births are buffered into a "pending" list during a tick and committed only at
 * tick end via {@link #commitTick()}. This avoids the classic agent-based
 * pitfall where newborns get to act on the same tick they were born.
 */
public class World {

    private final Grid grid;
    private final SimulationParameters parameters;
    private final Random random;
    private final List<Animal> animals = new ArrayList<>();
    private final List<Animal> animalsView = Collections.unmodifiableList(animals);
    private final List<Animal> pendingBirths = new ArrayList<>();

    /**
     * Construct an empty world. The grid is sized from {@code parameters} but
     * no grass and no animals are placed; that is the {@link com.predprey.sim.Simulation}'s
     * responsibility.
     *
     * @param parameters live tunables to expose to animals during {@code act()}
     * @param seed       seed for the shared {@link Random}; same seed → same dynamics
     */
    public World(SimulationParameters parameters, long seed) {
        this.parameters = parameters;
        this.grid = new Grid(parameters.getGridWidth(), parameters.getGridHeight());
        this.random = new Random(seed);
    }

    /** @return the underlying {@link Grid} of cells. */
    public Grid getGrid() { return grid; }

    /** @return the live, mutable simulation parameters. */
    public SimulationParameters getParameters() { return parameters; }

    /**
     * @return the shared seeded {@link Random} source. Animals draw from this
     *         so the simulation remains deterministic given the same seed.
     */
    public Random getRandom() { return random; }

    /**
     * @return an unmodifiable live view of the master animal list. Iteration
     *         observes ongoing changes (births, deaths) but {@code add} or
     *         {@code remove} on the returned list throws
     *         {@link UnsupportedOperationException}. Use {@link #placeAnimal},
     *         {@link #scheduleBirth}, and the kill-then-{@link #commitTick}
     *         pattern to mutate.
     */
    public List<Animal> getAnimals() { return animalsView; }

    /**
     * Place an animal on its starting cell. Used during world initialization.
     * The animal must have valid coordinates and the target cell must be empty.
     */
    public void placeAnimal(Animal animal) {
        Cell cell = grid.getCell(animal.getX(), animal.getY());
        if (cell.isOccupied()) {
            throw new IllegalStateException("Tried to place animal on occupied cell ("
                    + animal.getX() + "," + animal.getY() + ")");
        }
        cell.setOccupant(animal);
        animals.add(animal);
    }

    /**
     * Buffer a newborn for inclusion at the end of the current tick. The newborn
     * must already be placed on its target cell.
     */
    public void scheduleBirth(Animal newborn) {
        pendingBirths.add(newborn);
    }

    /**
     * Move an animal one step from its current position to {@code (toX, toY)}.
     * If the target cell is occupied by another animal the move is rejected and
     * the method returns {@code false}.
     */
    public boolean moveTo(Animal animal, int toX, int toY) {
        int wx = grid.wrapX(toX);
        int wy = grid.wrapY(toY);
        Cell target = grid.getCell(wx, wy);
        if (target.isOccupied() && target.getOccupant() != animal) {
            return false;
        }
        Cell origin = grid.getCell(animal.getX(), animal.getY());
        origin.clearOccupant();
        target.setOccupant(animal);
        animal.setPosition(wx, wy);
        return true;
    }

    /**
     * Look in the eight cells immediately around {@code (x, y)} for one that
     * is empty. The candidates are shuffled so reproduction does not have a
     * directional bias. Returns {@code null} when every neighbour is occupied.
     */
    public Cell findEmptyAdjacent(int x, int y) {
        List<Cell> neighbors = grid.getNeighbors(x, y);
        Collections.shuffle(neighbors, random);
        for (Cell c : neighbors) {
            if (!c.isOccupied()) return c;
        }
        return null;
    }

    /**
     * Find the nearest live animal of {@code preySpecies} within Chebyshev
     * distance {@code range} of {@code (x, y)}. Ties are broken by iteration
     * order (cells are visited ring by ring), which is good enough for our
     * purposes and avoids re-shuffling per query.
     */
    public Animal findNearestPrey(int x, int y, int range, Species preySpecies) {
        if (range <= 0) return null;
        Animal best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Cell c : grid.getCellsInRange(x, y, range)) {
            if (!c.isOccupied()) continue;
            Animal occ = c.getOccupant();
            if (!occ.isAlive() || occ.getSpecies() != preySpecies) continue;
            int d = grid.chebyshevDistance(x, y, c.getX(), c.getY());
            if (d < bestDist) {
                bestDist = d;
                best = occ;
            }
        }
        return best;
    }

    /**
     * Sweep dead animals off the grid and out of the master list, then merge
     * pending births. Should be called once per tick after every animal has
     * acted.
     */
    public void commitTick() {
        for (int i = animals.size() - 1; i >= 0; i--) {
            Animal a = animals.get(i);
            if (!a.isAlive()) {
                Cell cell = grid.getCell(a.getX(), a.getY());
                if (cell.getOccupant() == a) {
                    cell.clearOccupant();
                }
                animals.remove(i);
            }
        }
        animals.addAll(pendingBirths);
        pendingBirths.clear();
    }
}
