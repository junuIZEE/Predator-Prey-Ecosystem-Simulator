package com.predprey.model;

import com.predprey.sim.SimulationParameters;

/**
 * Predator species. Each tick a wolf:
 * <ol>
 *   <li>ages and pays a (somewhat larger than a rabbit's) per-step energy cost,</li>
 *   <li>dies if it has starved or reached its maximum age,</li>
 *   <li>scans every cell within Chebyshev distance {@code visionRange} for the
 *       nearest live rabbit; if one is in sight it takes a single step toward
 *       it (eating it if the step lands on its cell),</li>
 *   <li>otherwise moves to a random empty Moore-neighbour, and</li>
 *   <li>attempts to reproduce if its energy is at or above the threshold.</li>
 * </ol>
 * Vision range, reproduction threshold, and maximum age are all heritable, so
 * selective pressure (e.g. a population in which longer-vision wolves catch
 * more rabbits) gradually shifts trait means over many generations.
 */
public class Wolf extends Animal {

    /**
     * @param x      starting column
     * @param y      starting row
     * @param energy starting energy reserve
     * @param traits inherited (or default) trait bundle
     */
    public Wolf(int x, int y, double energy, Traits traits) {
        super(x, y, energy, traits);
    }

    @Override
    public Species getSpecies() {
        return Species.WOLF;
    }

    @Override
    public void act(World world) {
        SimulationParameters p = world.getParameters();

        incrementAge();
        changeEnergy(-p.getWolfEnergyPerStep());

        if (hasStarved() || hasDiedOfOldAge()) {
            kill();
            return;
        }

        boolean hunted = huntStep(world, p);
        if (!hunted) {
            moveRandomly(world);
        }
        tryReproduce(world, p);
    }

    /**
     * Look for the nearest rabbit within vision and take a single step toward
     * it (eating it if that step lands on the rabbit's cell). Returns
     * {@code true} iff such a directed move was attempted (whether or not the
     * step succeeded), so the caller knows not to fall back to random motion.
     */
    private boolean huntStep(World world, SimulationParameters p) {
        int vision = (int) Math.max(1, Math.round(getTraits().getVisionRange()));
        Animal prey = world.findNearestPrey(getX(), getY(), vision, Species.RABBIT);
        if (prey == null) return false;

        Grid g = world.getGrid();
        int dx = g.stepTowardX(getX(), prey.getX());
        int dy = g.stepTowardY(getY(), prey.getY());
        if (dx == 0 && dy == 0) return false;

        int targetX = g.wrapX(getX() + dx);
        int targetY = g.wrapY(getY() + dy);
        Cell target = g.getCell(targetX, targetY);

        if (target.isOccupied()) {
            Animal occ = target.getOccupant();
            if (occ.isAlive() && occ.getSpecies() == Species.RABBIT) {
                // Eat: kill prey, take its cell, gain energy. The setOccupant
                // call below overwrites the dead rabbit reference, so no
                // explicit clearOccupant on `target` is needed.
                occ.kill();
                Cell origin = g.getCell(getX(), getY());
                origin.clearOccupant();
                target.setOccupant(this);
                setPosition(targetX, targetY);
                changeEnergy(p.getWolfEnergyFromRabbit());
                return true;
            }
            // Cell is blocked by another wolf. Returning false lets the
            // caller fall through to random movement so the wolf doesn't
            // freeze staring at unreachable prey in dense packs.
            return false;
        }

        world.moveTo(this, targetX, targetY);
        return true;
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
     * free, split the parent's energy in half and place a mutated-trait pup
     * in that cell. The pup is buffered into {@code pendingBirths} and doesn't
     * act until the next tick.
     */
    private void tryReproduce(World world, SimulationParameters p) {
        if (getEnergy() < getTraits().getReproductionThreshold()) return;

        Cell birthCell = world.findEmptyAdjacent(getX(), getY());
        if (birthCell == null) return;

        double childEnergy = getEnergy() / 2.0;
        setEnergy(childEnergy);

        Traits childTraits = getTraits().mutated(world.getRandom(), p.getMutationRate());
        Wolf child = new Wolf(birthCell.getX(), birthCell.getY(), childEnergy, childTraits);
        birthCell.setOccupant(child);
        world.scheduleBirth(child);
    }
}
