package com.predprey.ui;

import com.predprey.model.Animal;
import com.predprey.model.Cell;
import com.predprey.model.Grid;
import com.predprey.model.Species;
import com.predprey.model.World;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

/**
 * Canvas-based renderer that paints the entire {@link com.predprey.model.World}
 * each frame. The grid background is two colours (green for grass, brown for
 * bare) and animals are drawn on top as filled circles (yellow for rabbits,
 * red for wolves).
 * <p>
 * Two render paths are used so the same component scales from tiny demo grids
 * up to 5000×5000:
 * <ul>
 *   <li><b>Rect path</b> ({@link #renderRects}) — used while the grid has at
 *       most {@link #FAST_PATH_CELLS} cells. Draws each cell with
 *       {@code fillRect} and each animal as a {@code fillOval}, inset slightly
 *       so the grass shows around it. Crisp, supports the circle visual.</li>
 *   <li><b>Pixel path</b> ({@link #renderPixels}) — used above the threshold.
 *       Writes the entire grid into a cached {@code WritableImage} (one pixel
 *       per cell) via a single {@code PixelWriter.setPixels} call, then draws
 *       the image scaled to fit the canvas. Two orders of magnitude faster
 *       than per-cell fill calls at multi-million-cell sizes; loses the
 *       circle aesthetic but at that zoom each cell is sub-pixel anyway.</li>
 * </ul>
 */
public class GridRenderer {

    /** Cell-count threshold above which the {@link #renderPixels} path is used. */
    private static final int FAST_PATH_CELLS = 500 * 500;

    private static final Color GRASS = Color.web("#365a1f");
    private static final Color BARE = Color.web("#7a5d36");
    private static final Color RABBIT_COLOR = Color.rgb(255, 247, 0);
    private static final Color WOLF_COLOR = Color.rgb(255, 0, 0);
    private static final Color BACKGROUND = Color.web("#1e1e1e");

    private final Canvas canvas;

    // Cached pixel buffer / image for the fast path. Reused across frames and
    // reallocated only when the grid dimensions change.
    private WritableImage pixelImage;
    private int[] pixelBuffer;

    public GridRenderer(Canvas canvas) {
        this.canvas = canvas;
    }

    public Canvas getCanvas() {
        return canvas;
    }

    /** Paint a single frame depicting the current state of {@code world}. */
    public void render(World world) {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        gc.setFill(BACKGROUND);
        gc.fillRect(0, 0, w, h);
        if (world == null) return;

        Grid grid = world.getGrid();
        if (grid.getWidth() * grid.getHeight() > FAST_PATH_CELLS) {
            renderPixels(gc, world, w, h);
        } else {
            renderRects(gc, world, w, h);
        }
    }

    // ---- Rect path (small grids) ----------------------------------

    private void renderRects(GraphicsContext gc, World world, double w, double h) {
        Grid grid = world.getGrid();
        double cellSize = Math.floor(Math.min(w / grid.getWidth(), h / grid.getHeight()));
        if (cellSize < 1) cellSize = 1;
        double offsetX = (w - cellSize * grid.getWidth()) / 2.0;
        double offsetY = (h - cellSize * grid.getHeight()) / 2.0;

        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                Cell c = grid.getCell(x, y);
                gc.setFill(c.hasGrass() ? GRASS : BARE);
                gc.fillRect(offsetX + x * cellSize, offsetY + y * cellSize, cellSize, cellSize);
            }
        }

        double pad = Math.max(0.0, cellSize * 0.1);
        double diameter = Math.max(1.0, cellSize - 2 * pad);
        for (Animal a : world.getAnimals()) {
            gc.setFill(a.getSpecies() == Species.RABBIT ? RABBIT_COLOR : WOLF_COLOR);
            gc.fillOval(offsetX + a.getX() * cellSize + pad,
                    offsetY + a.getY() * cellSize + pad,
                    diameter, diameter);
        }
    }

    // ---- Pixel path (large grids) ---------------------------------

    private void renderPixels(GraphicsContext gc, World world, double w, double h) {
        Grid grid = world.getGrid();
        int gw = grid.getWidth();
        int gh = grid.getHeight();

        if (pixelImage == null
                || (int) pixelImage.getWidth() != gw
                || (int) pixelImage.getHeight() != gh) {
            pixelImage = new WritableImage(gw, gh);
            pixelBuffer = new int[gw * gh];
        }

        int grassA = toArgb(GRASS);
        int bareA = toArgb(BARE);
        int rabbitA = toArgb(RABBIT_COLOR);
        int wolfA = toArgb(WOLF_COLOR);

        for (int y = 0; y < gh; y++) {
            int rowStart = y * gw;
            for (int x = 0; x < gw; x++) {
                pixelBuffer[rowStart + x] = grid.getCell(x, y).hasGrass() ? grassA : bareA;
            }
        }
        // Animals overwrite their cell pixel.
        for (Animal a : world.getAnimals()) {
            int idx = a.getY() * gw + a.getX();
            pixelBuffer[idx] = a.getSpecies() == Species.RABBIT ? rabbitA : wolfA;
        }

        PixelWriter pw = pixelImage.getPixelWriter();
        pw.setPixels(0, 0, gw, gh, PixelFormat.getIntArgbInstance(), pixelBuffer, 0, gw);

        double cellSize = Math.min(w / gw, h / gh);
        double drawW = cellSize * gw;
        double drawH = cellSize * gh;
        double offsetX = (w - drawW) / 2.0;
        double offsetY = (h - drawH) / 2.0;

        gc.setImageSmoothing(false);
        gc.drawImage(pixelImage, offsetX, offsetY, drawW, drawH);
    }

    private static int toArgb(Color c) {
        int a = (int) Math.round(c.getOpacity() * 255);
        int r = (int) Math.round(c.getRed() * 255);
        int g = (int) Math.round(c.getGreen() * 255);
        int b = (int) Math.round(c.getBlue() * 255);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
