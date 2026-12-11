package gg.darkutils.feat.performance;

import org.lwjgl.sdl.SDLTimer;

public final class Clocksource {
    // Keep the SDL epoch when switching clocks so existing client timestamps stay comparable.
    private static final long SDL_TIME_OFFSET = measureSdlTimeOffset();

    private Clocksource() {
        super();

        throw new UnsupportedOperationException("static-only class");
    }

    private static final long measureSdlTimeOffset() {
        long shortestSample = Long.MAX_VALUE;
        long offset = 0;
        // The first native call can initialize the binding. Prefer the closest pair of reads.
        for (int sample = 0; sample < 5; sample++) {
            final long before = System.nanoTime();
            final long sdlNanos = SDLTimer.SDL_GetTicksNS();
            final long elapsed = System.nanoTime() - before;
            if (elapsed < shortestSample) {
                shortestSample = elapsed;
                offset = sdlNanos - (before + elapsed / 2);
            }
        }
        return offset;
    }

    public static final long getNanos() {
        return System.nanoTime() + Clocksource.SDL_TIME_OFFSET;
    }
}
