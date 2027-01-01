package gg.darkutils.utils;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import org.jetbrains.annotations.NotNull;

/** Loaded only when Iris is present. */
final class IrisCompatibility {
    private IrisCompatibility() {
        throw new UnsupportedOperationException("static-only class");
    }

    static final void assignPipelines(@NotNull final RenderPipeline lines, @NotNull final RenderPipeline fills) {
        // Iris 1.12 disables Improved Transparency with shaders and maps vanilla debug boxes itself.
        final var iris = IrisApi.getInstance();
        iris.assignPipeline(lines, IrisProgram.LINES);
        iris.assignPipeline(fills, IrisProgram.BASIC);
    }
}
