package com.itmecasey.microfx.core.pool;

/** How a particle moves and is drawn. */
public final class Kind {
    /** Drifts, slows down and fades. */
    public static final byte DUST = 0;
    /** Pops up, falls and glows. */
    public static final byte SPARK = 1;
    /** Flat streak on the water; vx and vz hold the direction away from the solid block, and it does not travel. */
    public static final byte FOAM = 2;

    private Kind() {
    }
}
