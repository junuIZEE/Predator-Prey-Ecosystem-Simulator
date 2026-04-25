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

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    /** @return positive remainder of {@code v mod m}, never negative. */
    private static int wrap(int v, int m) {
        int r = v % m;
        return r < 0 ? r + m : r;
    }

    public int wrapX(int x) { return wrap(x, width); }
    public int wrapY(int y) { return wrap(y, height); }

    /**
     * Fetch the cell at the given coordinates. Coordinates are wrapped, so any
     * integer pair is valid.
     */
    public Cell getCell(int x, int y) {
        return cells[wrapX(x)][wrapY(y)];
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
