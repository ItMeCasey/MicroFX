package com.itmecasey.microfx.core.pool;

/** How a particle moves and is drawn. */
public final class Kind {
    /** Drifts, slows down and fades. */
    public static final byte DUST = 0;
    /** Pops up, falls and glows. */
    public static final byte SPARK = 1;
    /** Flat fleck on the water; it washes out and back: vx and vz point away from the solid block, vy is how far. */
    public static final byte FOAM = 2;
    /** Spray off the foot of a waterfall; rises and spreads. */
    public static final byte MIST = 3;
    /** A speck hanging in cave air. */
    public static final byte MOTE = 4;

    private Kind() {
    }
}
