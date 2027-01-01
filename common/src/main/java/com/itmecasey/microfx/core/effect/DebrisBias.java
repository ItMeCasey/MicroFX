package com.itmecasey.microfx.core.effect;

/** Turns a break chip's velocity away from the player who broke the block. */
public final class DebrisBias {
    private DebrisBias() {
    }

    /**
     * Blends the chip's direction toward "away": the player's look direction, leaned into the face that was hit.
     * The chip keeps its speed.
     *
     * @param velocity x, y, z; changed in place
     * @param bias     0 leaves it alone, 1 points it straight away
     */
    public static void apply(double[] velocity, double lookX, double lookY, double lookZ,
                             int faceX, int faceY, int faceZ, double bias) {
        double amount = Math.max(0, Math.min(1, bias));
        double ax = lookX - faceX * 0.5, ay = lookY - faceY * 0.5, az = lookZ - faceZ * 0.5;
        double away = Math.sqrt(ax * ax + ay * ay + az * az);
        double speed = Math.sqrt(velocity[0] * velocity[0] + velocity[1] * velocity[1] + velocity[2] * velocity[2]);
        if (away < 1.0e-6 || amount == 0) {
            return;
        }
        double scale = speed / away * amount;
        velocity[0] = velocity[0] * (1 - amount) + ax * scale;
        velocity[1] = velocity[1] * (1 - amount) + ay * scale;
        velocity[2] = velocity[2] * (1 - amount) + az * scale;
    }
}
