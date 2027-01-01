package com.itmecasey.microfx.core.effect;

/** The blocks the foam scan asks about. */
public interface WaterView {
    /** False when the 16-block chunk section surely has no water, so the scan can skip it. */
    boolean sectionMayHaveWater(int blockX, int blockY, int blockZ);

    /** Water with no water above it. */
    boolean isSurfaceWater(int blockX, int blockY, int blockZ);

    boolean isSolid(int blockX, int blockY, int blockZ);

    /** The foot of a waterfall: falling water landing on a pool or on the ground. */
    default boolean isFallBase(int blockX, int blockY, int blockZ) {
        return false;
    }

    /** Height of the water surface inside its block, 0 to 1. */
    double surfaceHeight(int blockX, int blockY, int blockZ);
}
