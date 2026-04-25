package com.predprey;

import com.predprey.sim.PopulationSnapshot;
import com.predprey.sim.Simulation;
import com.predprey.sim.SimulationParameters;

/**
 * Headless smoke test: runs the simulation for a fixed number of ticks and
 * prints population samples. Used during parameter tuning to verify that the
 * default parameters produce plausible Lotka-Volterra-style oscillations
 * (i.e. neither species goes extinct in the first few hundred ticks).
 *
 * <p>Run with: {@code java -cp target/classes com.predprey.SimulationSmokeTest}
 */
public final class SimulationSmokeTest {

    public static void main(String[] args) {
        int totalTicks = args.length > 0 ? Integer.parseInt(args[0]) : 1500;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 42L;

        SimulationParameters params = new SimulationParameters();
        Simulation sim = new Simulation(params, seed);

        System.out.printf("Initial: rabbits=%d wolves=%d%n",
                sim.getLatestSnapshot().getRabbits(),
                sim.getLatestSnapshot().getWolves());

        int sampleEvery = Math.max(1, totalTicks / 30);
        int peakRabbits = 0, peakWolves = 0;
        int extinctionStep = -1;

        for (int t = 1; t <= totalTicks; t++) {
            sim.step();
            PopulationSnapshot s = sim.getLatestSnapshot();
            peakRabbits = Math.max(peakRabbits, s.getRabbits());
            peakWolves = Math.max(peakWolves, s.getWolves());

            if (t % sampleEvery == 0) {
                System.out.printf("tick %5d  rabbits=%4d  wolves=%4d  grass=%4d%n",
                        s.getStep(), s.getRabbits(), s.getWolves(), s.getGrassCells());
            }

            if (extinctionStep < 0 && (s.getRabbits() == 0 || s.getWolves() == 0)) {
                extinctionStep = t;
            }
        }

        PopulationSnapshot last = sim.getLatestSnapshot();
        System.out.println();
        System.out.printf("Peak rabbits: %d   Peak wolves: %d%n", peakRabbits, peakWolves);
        System.out.printf("Final:        rabbits=%d  wolves=%d  grass=%d%n",
                last.getRabbits(), last.getWolves(), last.getGrassCells());
        if (extinctionStep > 0) {
            System.out.printf("[!] One species first hit zero at tick %d%n", extinctionStep);
        } else {
            System.out.println("[ok] Both species survived all ticks.");
        }
        System.out.printf("Avg wolf vision drift: %.3f -> %.3f%n",
                params.getWolfVisionRange(), last.getAvgWolfVision());
    }
}
