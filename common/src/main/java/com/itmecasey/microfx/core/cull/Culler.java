package com.itmecasey.microfx.core.cull;

/** Distance, then view: the check every module makes before doing any work for a position. */
public final class Culler {
    private final ViewTest view;
    private double x, y, z;

    public Culler(ViewTest view) {
        this.view = view;
    }

    public void camera(double cx, double cy, double cz) {
        x = cx;
        y = cy;
        z = cz;
    }

    public double cameraX() {
        return x;
    }

    public double cameraY() {
        return y;
    }

    public double cameraZ() {
        return z;
    }

    public boolean visible(double px, double py, double pz, double maxDistance) {
        return visible(px, py, pz, maxDistance, 0.5);
    }

    public boolean visible(double px, double py, double pz, double maxDistance, double radius) {
        double dx = px - x, dy = py - y, dz = pz - z;
        return dx * dx + dy * dy + dz * dz <= maxDistance * maxDistance && view.inView(px, py, pz, radius);
    }
}
