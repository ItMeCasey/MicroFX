package com.itmecasey.microfx.core.effect;

/** One kind of micro-detail. The loader side feeds it what it sees; {@link #tick} turns that into particles. */
public interface ClientMicroEffect {
    String id();

    default void tick(long gameTime) {
    }

    /** Forgets everything, on leaving a world or when the module is turned off. */
    void reset();
}
