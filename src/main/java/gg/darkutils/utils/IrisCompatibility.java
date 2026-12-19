package gg.darkutils.utils;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/** Loaded only when Iris is present. */
final class IrisCompatibility {
    private IrisCompatibility() {
        throw new UnsupportedOperationException("static-only class");
    }

    static final void assignPipelines(@NotNull final RenderPipeline lines, @NotNull final RenderPipeline fills) {
        final var iris = IrisApi.getInstance();
        iris.assignPipeline(lines, IrisProgram.LINES);
        iris.assignPipeline(fills, IrisProgram.BASIC);
    }

    // Iris 1.11.4 has no mapping for DEBUG_FILLED_BOX. Mirror vanilla without changing its global mapping.
    static final RenderType createDepthTestedFills() {
        final var pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath("darkutils", "pipeline/depth_tested_fills"))
                .build());
        IrisApi.getInstance().assignPipeline(pipeline, IrisProgram.BASIC);
        return RenderType.create("darkutils/depth_tested_fills", RenderSetup.builder(pipeline)
                .sortOnUpload()
                .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                .createRenderSetup());
    }
}
