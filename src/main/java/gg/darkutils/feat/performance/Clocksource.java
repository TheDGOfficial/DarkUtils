package gg.darkutils.feat.performance;

import org.lwjgl.glfw.GLFW;

public final class Clocksource {
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    // Sample lazily on the first optimized GLFW-backed read, after GLFW initialization.
    private static final long GLFW_TIME_OFFSET = measureGlfwTimeOffset();

    private Clocksource() {
        super();

        throw new UnsupportedOperationException("static-only class");
    }

    private static final long measureGlfwTimeOffset() {
        long shortestSample = Long.MAX_VALUE;
        long offset = 0;
        // The first native call can initialize the binding. Prefer the closest pair of reads.
        for (int sample = 0; sample < 5; sample++) {
            final long before = System.nanoTime();
            final double glfwSeconds = GLFW.glfwGetTime();
            final long elapsed = System.nanoTime() - before;
            if (elapsed < shortestSample) {
                shortestSample = elapsed;
                offset = (long) (glfwSeconds * NANOS_PER_SECOND) - (before + elapsed / 2);
            }
        }
        return offset;
    }

    public static final long getNanos() {
        return System.nanoTime() + GLFW_TIME_OFFSET;
    }

    public static final double getSeconds() {
        return getNanos() / NANOS_PER_SECOND;
    }
}
