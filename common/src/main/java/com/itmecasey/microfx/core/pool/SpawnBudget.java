package com.itmecasey.microfx.core.pool;

/** The new particles still allowed this tick, shared by all modules. */
public final class SpawnBudget {
    private int remaining;

    public void reset(int perTick) {
        remaining = Math.max(0, perTick);
    }

    public boolean available() {
        return remaining > 0;
    }

    public boolean take() {
        if (remaining <= 0) {
            return false;
        }
        remaining--;
        return true;
    }
}
