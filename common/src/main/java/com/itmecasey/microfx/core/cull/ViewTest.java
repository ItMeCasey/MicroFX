package com.itmecasey.microfx.core.cull;

/** Whether a sphere is inside the camera's view. */
public interface ViewTest {
    boolean inView(double x, double y, double z, double radius);
}
