package com.predprey.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Fixed-size 2D array of {@link Cell}s with toroidal coordinate wrapping.
 * <p>
 * Toroidal topology (the grid wraps at every edge so the rightmost column is
 * adjacent to the leftmost) is used because it eliminates corner artifacts and
 * keeps the spatial dynamics homogeneous: an animal living at the edge has
 * exactly the same eight neighbours an animal in the centre does.
 */
public class Grid {

    private final int width;
    private final int height;
    private final Cell[][] cells;
    /**
     * Running count of cells with grass, kept in sync by every mutation
     * through {@link #setGrass(int, int, boolean)}. Lets snapshot recording
     * be O(1) instead of O(W·H) on every tick — material at multi-million-cell
     * grid sizes.
     */
    private int grassCount = 0;

    /**
     * Allocate a {@code width × height} grid of empty cells.
     *
     * @param width  number of columns (must be {@code > 0})
     * @param height number of rows (must be {@code > 0})
     * @throws IllegalArgumentException if either dimension is non-positive
     */
    public Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Grid dimensions must be positive");
        }
        this.width = width;
        this.height = height;
        this.cells = new Cell[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                cells[x][y] = new Cell(x, y, false);
            }
        }
    }

    /** @return number of columns. */
    public int getWidth() { return width; }

    /** @return number of rows. */
    public int getHeight() { return height; }

    /** @return positive remainder of {@code v mod m}, never negative. */
    private static int wrap(int v, int m) {
        int r = v % m;
        return r < 0 ? r + m : r;
    }

    /**
     * @param x any integer column index, possibly out-of-bounds
     * @return the equivalent in-bounds column after toroidal wrap-around
     */
    public int wrapX(int x) { return wrap(x, width); }

    /**
     * @param y any integer row index, possibly out-of-bounds
     * @return the equivalent in-bounds row after toroidal wrap-around
     */
    public int wrapY(int y) { return wrap(y, height); }

    /**
     * Fetch the cell at the given coordinates. Coordinates are wrapped, so any
     * integer pair is valid.
     *
     * @param x column (any integer; wrapped)
     * @param y row (any integer; wrapped)
     * @return the cell at the wrapped coordinates
     */
    public Cell getCell(int x, int y) {
        return cells[wrapX(x)][wrapY(y)];
    }

    /**
     * Set the grass state of the cell at {@code (x, y)} and update the running
     * grass counter accordingly. This is the only supported way to mutate
     * grass — {@code Cell.setGrass} is package-private so the counter cannot
     * drift out of sync.
     *
     * @param x        column (wrapped)
     * @param y        row (wrapped)
     * @param hasGrass new grass state
     */
    public void setGrass(int x, int y, boolean hasGrass) {
        Cell c = getCell(x, y);
        if (c.hasGrass() == hasGrass) return;
        c.setGrass(hasGrass);
        if (hasGrass) grassCount++;
        else grassCount--;
    }

    /** @return the number of cells currently growing grass. */
    public int getGrassCount() {
        return grassCount;
    }

    /**
     * Collect the eight cells that surround {@code (x, y)} (i.e. the Moore
     * neighbourhood, excluding the centre cell itself).
     */
    public List<Cell> getNeighbors(int x, int y) {
        List<Cell> out = new ArrayList<>(8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                out.add(getCell(x + dx, y + dy));
            }
        }
        return out;
    }

    /**
     * Collect every cell within Chebyshev distance {@code range} of {@code (x, y)},
     * excluding the centre. Used for vision queries.
     */
    public List<Cell> getCellsInRange(int x, int y, int range) {
        if (range <= 0) return new ArrayList<>();
        int diameter = 2 * range + 1;
        List<Cell> out = new ArrayList<>(diameter * diameter - 1);
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -range; dy <= range; dy++) {
                if (dx == 0 && dy == 0) continue;
                out.add(getCell(x + dx, y + dy));
            }
        }
        return out;
    }

    /**
     * Chebyshev distance between two grid points, accounting for toroidal wrap.
     * This is the natural "king's-move" distance metric for Moore-neighbour grids.
     */
    public int chebyshevDistance(int x1, int y1, int x2, int y2) {
        int dx = Math.min(wrap(x1 - x2, width), wrap(x2 - x1, width));
        int dy = Math.min(wrap(y1 - y2, height), wrap(y2 - y1, height));
        return Math.max(dx, dy);
    }

    /**
     * Return the signed step (-1, 0, or +1) along the X axis that moves from
     * {@code fromX} towards {@code toX} along the shorter toroidal path.
     */
    public int stepTowardX(int fromX, int toX) {
        int forward = wrap(toX - fromX, width);
        int backward = wrap(fromX - toX, width);
        if (forward == 0) return 0;
        return forward <= backward ? 1 : -1;
    }

    public int stepTowardY(int fromY, int toY) {
        int forward = wrap(toY - fromY, height);
        int backward = wrap(fromY - toY, height);
        if (forward == 0) return 0;
        return forward <= backward ? 1 : -1;
    }
}
