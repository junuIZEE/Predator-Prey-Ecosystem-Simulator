package com.predprey.model;

/**
 * The kinds of animal that exist in the simulation. Cells without an animal
 * occupant simply hold {@code null} rather than a sentinel species value.
 */
public enum Species {
    /** Prey: moves randomly, eats grass, reproduces when well-fed, dies of starvation or old age. */
    RABBIT,

    /** Predator: scans for nearby rabbits and chases them; dies of starvation or old age. */
    WOLF
}
