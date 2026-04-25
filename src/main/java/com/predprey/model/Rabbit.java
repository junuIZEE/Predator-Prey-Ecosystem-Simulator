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
        if (!isAlive()) return;
        tryReproduce(world, p);
    }

    private void eatGrassHere(World world, SimulationParameters p) {
        Cell cell = world.getGrid().getCell(getX(), getY());
        if (cell.hasGrass()) {
            cell.setGrass(false);
            changeEnergy(p.getRabbitEnergyFromGrass());
        }
    }

    private void moveRandomly(World world) {
        Cell target = world.findEmptyAdjacent(getX(), getY());
        if (target != null) {
            world.moveTo(this, target.getX(), target.getY());
        }
    }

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
