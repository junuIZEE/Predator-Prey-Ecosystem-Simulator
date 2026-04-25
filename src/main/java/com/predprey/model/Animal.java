package com.predprey.model;

/**
 * Abstract base class for every mobile, energy-consuming entity in the world.
 * <p>
 * Subclasses define species-specific behaviour by overriding {@link #act(World)}.
 * The base class provides the common state (position, energy, age, traits, alive
 * flag) and the helpers needed to manipulate it.
 * <p>
 * Death is modelled by setting {@link #alive} to {@code false} (a "tombstone"
 * flag). The tombstone lets the simulation safely iterate through animals that
 * may die mid-tick without {@code ConcurrentModificationException}; dead
 * animals are then removed in a sweep at the end of each tick by
 * {@link World#commitTick()}.
 */
public abstract class Animal {

    private int x;
    private int y;
    private double energy;
    private int age;
    private final Traits traits;
    private boolean alive = true;

    /**
     * @param x       starting column
     * @param y       starting row
     * @param energy  starting energy reserve
     * @param traits  inherited trait bundle (never {@code null})
     */
    protected Animal(int x, int y, double energy, Traits traits) {
        this.x = x;
        this.y = y;
        this.energy = energy;
        this.traits = traits;
    }

    /**
     * Advance this animal by exactly one simulation tick. Implementations are
     * expected to handle aging, energy decay, behaviour (eat/move/hunt),
     * reproduction, and death checks.
     *
     * @param world facade through which the animal interacts with its environment
     */
    public abstract void act(World world);

    /** @return the species this animal belongs to. */
    public abstract Species getSpecies();

    // ---- Position --------------------------------------------------

    /** @return the current X coordinate (column index in the grid). */
    public int getX() { return x; }

    /** @return the current Y coordinate (row index in the grid). */
    public int getY() { return y; }

    /**
     * Update the recorded position of this animal. The caller is responsible for
     * keeping the grid in sync — typically via {@link World#moveTo}, which
     * calls this method only after the source and destination cells are
     * adjusted.
     *
     * @param x new column index
     * @param y new row index
     */
    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    // ---- Energy ----------------------------------------------------

    /** @return the current energy reserve; {@code <= 0} means the animal has starved. */
    public double getEnergy() { return energy; }

    /**
     * Adjust the energy reserve by a signed delta. Equivalent to
     * {@code setEnergy(getEnergy() + delta)}.
     *
     * @param delta amount to add (positive) or subtract (negative)
     */
    public void changeEnergy(double delta) { this.energy += delta; }

    /**
     * Replace the energy reserve with the supplied absolute value. Used by the
     * reproduction logic, which splits a parent's reserve in half.
     *
     * @param energy new energy value
     */
    public void setEnergy(double energy) { this.energy = energy; }

    // ---- Age -------------------------------------------------------

    /** @return number of ticks this animal has been alive. */
    public int getAge() { return age; }

    /** Increase the age counter by exactly one tick. */
    public void incrementAge() { this.age++; }

    // ---- Lifecycle -------------------------------------------------

    /** @return {@code true} if this animal has not yet been killed. */
    public boolean isAlive() { return alive; }

    /**
     * Mark this animal dead. The grid and master animal list are not modified
     * here — that cleanup happens in {@link World#commitTick()} once every
     * animal in the current tick has finished acting.
     */
    public void kill() { this.alive = false; }

    /** @return {@code true} if the energy reserve has dropped to zero or below. */
    public boolean hasStarved() { return energy <= 0.0; }

    /** @return {@code true} if the age has reached the trait-defined maximum. */
    public boolean hasDiedOfOldAge() { return age >= traits.getMaxAge(); }

    // ---- Traits ----------------------------------------------------

    /** @return the (immutable) heritable trait bundle this animal was born with. */
    public Traits getTraits() { return traits; }
}
