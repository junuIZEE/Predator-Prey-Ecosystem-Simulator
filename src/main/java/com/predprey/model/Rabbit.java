package com.predprey.model;

import com.predprey.sim.SimulationParameters;

/**
 * Prey species. Each tick a rabbit:
 * <ol>
 *   <li>ages and pays a small energy cost simply for existing,</li>
 *   <li>dies if it has starved or reached its (heritable) maximum age,</li>
 *   <li>eats grass on its current cell if any is growing,</li>
 *   <li>moves to a random empty Moore-neighbour, and</li>
 *   <li>attempts to reproduce if its energy is at or above its (heritable)
 *       reproduction threshold.</li>
 * </ol>
 * Movement is uniformly random — there is no predator-avoidance heuristic. The
 * Lotka-Volterra-style oscillation arises purely from the local interaction of
 * many such "stupid" rabbits with the grass-and-wolf environment.
 */
public class Rabbit extends Animal {

    /**
     * @param x      starting column
     * @param y      starting row
     * @param energy starting energy reserve
     * @param traits inherited (or default) trait bundle
     */
    public Rabbit(int x, int y, double energy, Traits traits) {
        super(x, y, energy, traits);
    }

    @Override
    public Species getSpecies() {
        return Species.RABBIT;
    }

    @Override
    public void act(World world) {
        SimulationParameters p = world.getParameters();

        incrementAge();
        changeEnergy(-p.getRabbitEnergyPerStep());

        if (hasStarved() || hasDiedOfOldAge()) {
            kill();
            return;
        }

        eatGrassHere(world, p);
        moveRandomly(world);
        tryReproduce(world, p);
    }

    /** Consume the grass on this rabbit's current cell, if any, gaining energy. */
    private void eatGrassHere(World world, SimulationParameters p) {
        Grid grid = world.getGrid();
        if (grid.getCell(getX(), getY()).hasGrass()) {
            grid.setGrass(getX(), getY(), false);
            changeEnergy(p.getRabbitEnergyFromGrass());
        }
    }

    /** Step into a randomly chosen empty Moore-neighbour, or stay put if none is free. */
    private void moveRandomly(World world) {
        Cell target = world.findEmptyAdjacent(getX(), getY());
        if (target != null) {
            world.moveTo(this, target.getX(), target.getY());
        }
    }

    /**
     * If energy ≥ {@code traits.reproductionThreshold} and an adjacent cell is
     * free, split the parent's energy in half and place a mutated-trait child
     * in that cell. The child is buffered into {@code pendingBirths} and
     * doesn't act until the next tick.
     */
    private void tryReproduce(World world, SimulationParameters p) {
        if (getEnergy() < getTraits().getReproductionThreshold()) return;

        Cell birthCell = world.findEmptyAdjacent(getX(), getY());
        if (birthCell == null) return;

        double childEnergy = getEnergy() / 2.0;
        setEnergy(childEnergy);

        Traits childTraits = getTraits().mutated(world.getRandom(), p.getMutationRate());
        Rabbit child = new Rabbit(birthCell.getX(), birthCell.getY(), childEnergy, childTraits);
        birthCell.setOccupant(child);
        world.scheduleBirth(child);
    }
}
