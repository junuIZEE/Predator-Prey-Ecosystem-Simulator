package com.predprey.model;

import java.util.Random;

/**
 * Heritable, mutatable trait bundle carried by an {@link Animal}.
 * <p>
 * Traits are passed from parent to offspring during reproduction with a small
 * random variation, allowing emergent natural-selection-like behaviour over many
 * generations: animals whose trait values better fit the current environment leave
 * more descendants, gradually shifting the population mean.
 *
 * @see Animal#getTraits()
 */
public final class Traits {

    private final double visionRange;
    private final double reproductionThreshold;
    private final double maxAge;

    /**
     * Create a fully specified trait bundle.
     *
     * @param visionRange           how far (in cells, Chebyshev distance) the animal
     *                              can sense prey. Only meaningful for predators;
     *                              non-hunting species ignore this value.
     * @param reproductionThreshold energy level at or above which the animal will
     *                              attempt to reproduce.
     * @param maxAge                the age (in simulation ticks) at which the animal
     *                              dies of old age.
     */
    public Traits(double visionRange, double reproductionThreshold, double maxAge) {
        this.visionRange = visionRange;
        this.reproductionThreshold = reproductionThreshold;
        this.maxAge = maxAge;
    }

    /**
     * @return how far (in cells, Chebyshev distance) the carrier can sense
     *         prey. Only meaningful for predators.
     */
    public double getVisionRange() {
        return visionRange;
    }

    /**
     * @return energy level at or above which the carrier will attempt to
     *         reproduce on its next tick.
     */
    public double getReproductionThreshold() {
        return reproductionThreshold;
    }

    /**
     * @return age (in simulation ticks) at which the carrier dies of old age.
     */
    public double getMaxAge() {
        return maxAge;
    }

    /**
     * Produce a mutated copy of this trait bundle for an offspring.
     * Each trait is independently perturbed by a uniform random factor in
     * {@code [1 - mutationRate, 1 + mutationRate]}.
     *
     * @param random       random source used for mutation
     * @param mutationRate fraction by which each trait may vary (e.g. 0.05 = ±5%)
     * @return a new {@code Traits} instance for the offspring
     */
    public Traits mutated(Random random, double mutationRate) {
        return new Traits(
                jitter(visionRange, random, mutationRate),
                jitter(reproductionThreshold, random, mutationRate),
                jitter(maxAge, random, mutationRate)
        );
    }

    private static double jitter(double value, Random random, double rate) {
        double factor = 1.0 + (random.nextDouble() * 2.0 - 1.0) * rate;
        return value * factor;
    }

    @Override
    public String toString() {
        return String.format("Traits[vision=%.2f, reproThreshold=%.2f, maxAge=%.0f]",
                visionRange, reproductionThreshold, maxAge);
    }
}
