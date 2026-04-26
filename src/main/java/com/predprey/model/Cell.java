package com.predprey.model;

/**
 * A single tile of the simulated world.
 * <p>
 * Each cell tracks its own immutable coordinates, a boolean indicating whether
 * grass is currently growing there, and an optional reference to the
 * {@link Animal} currently standing on it. The "one agent per cell" rule
 * implies {@code occupant} is either {@code null} or a single animal — never a
 * collection.
 */
public class Cell {

    private final int x;
    private final int y;
    private boolean hasGrass;
    private Animal occupant;

    /**
     * @param x        column index of this cell in its parent {@link Grid}
     * @param y        row index of this cell in its parent {@link Grid}
     * @param hasGrass initial grass state ({@code true} means grass is present)
     */
    public Cell(int x, int y, boolean hasGrass) {
        this.x = x;
        this.y = y;
        this.hasGrass = hasGrass;
    }

    /** @return this cell's column index. */
    public int getX() { return x; }

    /** @return this cell's row index. */
    public int getY() { return y; }

    /** @return {@code true} if grass is currently growing on this cell. */
    public boolean hasGrass() { return hasGrass; }

    /**
     * Package-private grass-state mutator used only by {@link Grid}, which
     * pairs the write with an update to its running grass counter. External
     * callers must go through {@link Grid#setGrass(int, int, boolean)} so that
     * counter and per-cell state stay in sync.
     *
     * @param hasGrass new grass state
     */
    void setGrass(boolean hasGrass) { this.hasGrass = hasGrass; }

    /** @return {@code true} if an animal currently stands on this cell. */
    public boolean isOccupied() { return occupant != null; }

    /** @return the animal on this cell, or {@code null} if the cell is empty. */
    public Animal getOccupant() { return occupant; }

    /**
     * Place an animal on this cell. Callers are expected to clear the previous
     * occupant first; this method does no consistency checking.
     *
     * @param occupant the animal taking the cell
     */
    public void setOccupant(Animal occupant) { this.occupant = occupant; }

    /** Remove the current occupant from this cell, leaving it empty. */
    public void clearOccupant() { this.occupant = null; }
}
