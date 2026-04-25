package com.predprey.sim;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * Writes a list of {@link PopulationSnapshot}s out as a CSV file. The columns
 * are deliberately denormalised: every snapshot row contains both the raw
 * species counts and the per-species trait averages, so a single export can be
 * loaded into any external tool (Excel, Python, R, GNUplot) for further
 * analysis without joins.
 */
public final class CsvExporter {

    private CsvExporter() { /* static-only */ }

    /** Header row written at the top of every export. */
    public static final String HEADER =
            "step,rabbits,wolves,grass_cells,"
                    + "avg_rabbit_repro_threshold,avg_rabbit_max_age,"
                    + "avg_wolf_vision,avg_wolf_repro_threshold,avg_wolf_max_age";

    /**
     * Write {@code history} to {@code file}, overwriting any existing content.
     *
     * @throws IOException if the file cannot be written
     */
    public static void export(List<PopulationSnapshot> history, File file) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            w.write(HEADER);
            w.newLine();
            for (PopulationSnapshot s : history) {
                w.write(formatRow(s));
                w.newLine();
            }
        }
    }

    private static String formatRow(PopulationSnapshot s) {
        return String.format("%d,%d,%d,%d,%.4f,%.4f,%.4f,%.4f,%.4f",
                s.getStep(),
                s.getRabbits(),
                s.getWolves(),
                s.getGrassCells(),
                s.getAvgRabbitReproThreshold(),
                s.getAvgRabbitMaxAge(),
                s.getAvgWolfVision(),
                s.getAvgWolfReproThreshold(),
                s.getAvgWolfMaxAge());
    }
}
