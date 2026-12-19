package gg.darkutils.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class RenderUtils {
    /**
     * Chat aligned x position, vanilla uses this x value when rendering text in chat.
     */
    public static final int CHAT_ALIGNED_X = 2;
    /**
     * Middle aligned y position, calculating based on current window size.
     */
    public static final @NotNull IntSupplier MIDDLE_ALIGNED_Y = RenderUtils::getMiddleOfScreenYCoordinate;
    /**
     * Holds the formatting to text color cache.
     */
    private static final @NotNull Supplier<Map<ChatFormatting, TextColor>> FORMATTING_TO_TEXT_COLOR = LazyConstants.lazyConstantOf(() -> LazyConstants.lazyMapOf(
            Set.copyOf(Arrays.asList(ChatFormatting.values())),
            formatting -> Objects.requireNonNull(
                    TextColor.fromLegacyFormat(formatting),
                    "Formatting must convert to TextColor"
            )
    ));
    /**
     * Holds the item to empty ItemStack cache.
     */
    private static final @NotNull Supplier<Map<Item, ItemStack>> ITEM_TO_ITEM_STACK = LazyConstants.lazyConstantOf(() -> LazyConstants.lazyMapOf(
            Set.copyOf(BuiltInRegistries.ITEM.stream().toList()),
            ItemStack::new
    ));
    /**
     * Holds the empty OrderedText.
     */
    private static final @NotNull Supplier<FormattedCharSequence> EMPTY_ORDERED_TEXT = LazyConstants.lazyConstantOf(() -> Component.nullToEmpty("").getVisualOrderText());

    private RenderUtils() {
        super();

        throw new UnsupportedOperationException("static utility class");
    }

    @NotNull
    public static final RenderUtils.RenderingText createRenderingText() {
        return new RenderUtils.RenderingText();
    }

    private static final int getMiddleOfScreenYCoordinate() {
        final var client = Minecraft.getInstance();
        return (client.getWindow().getGuiScaledHeight() >> 1) - (client.font.lineHeight >> 1);
    }

    private static final int convertFormattingToRGBA(@NotNull final ChatFormatting color) {
        return RenderUtils.FORMATTING_TO_TEXT_COLOR.get().get(color).getValue();
    }

    private static final int convertFormattingToOpaqueColor(@NotNull final ChatFormatting color) {
        // set alpha to 255 otherwise will be invisible
        return 0xFF00_0000 | RenderUtils.convertFormattingToRGBA(color);
    }

    public static final void renderText(@NotNull final GuiGraphicsExtractor context, @NotNull final RenderUtils.RenderingText text, final int x, final int y, @NotNull final ChatFormatting color) {
        RenderUtils.renderText(context, text, x, () -> y, color);
    }

    public static final void renderText(@NotNull final GuiGraphicsExtractor context, @NotNull final RenderUtils.RenderingText text, final int x, @NotNull final IntSupplier y, @NotNull final ChatFormatting color) {
        RenderUtils.renderText(context, text, () -> x, y, color);
    }

    private static final void renderText(@NotNull final GuiGraphicsExtractor context, @NotNull final RenderUtils.RenderingText text, final IntSupplier x, @NotNull final IntSupplier y, @NotNull final ChatFormatting color) {
        context.text(Minecraft.getInstance().font, text.orderedText, x.getAsInt(), y.getAsInt(), RenderUtils.convertFormattingToOpaqueColor(color), false);
    }

    public static final int middleAlignedXForText(@NotNull final RenderUtils.RenderingText text) {
        return (Minecraft.getInstance().getWindow().getGuiScaledWidth() >> 1) - (text.getWidth() >> 1);
    }

    public static final void renderItem(@NotNull final GuiGraphicsExtractor context, @NotNull final Item item, final int x, final int y) {
        RenderUtils.renderItem(context, item, x, () -> y);
    }

    private static final void renderItem(@NotNull final GuiGraphicsExtractor context, @NotNull final Item item, final int x, @NotNull final IntSupplier y) {
        RenderUtils.renderItem(context, item, () -> x, y);
    }

    private static final void renderItem(@NotNull final GuiGraphicsExtractor context, @NotNull final Item item, final IntSupplier x, @NotNull final IntSupplier y) {
        context.fakeItem(RenderUtils.ITEM_TO_ITEM_STACK.get().get(item), x.getAsInt(), y.getAsInt(), 0);
    }

    private static final class ThroughWalls {
        private static final RenderType LINES = create("waypoint_lines", RenderPipelines.LINES_SNIPPET, null);
        private static final RenderType FILLS = create("waypoint_fills", RenderPipelines.DEBUG_FILLED_SNIPPET,
                RenderPipelines.OIT_DEBUG_FILLED_SNIPPET);

        static {
            if (FabricLoader.getInstance().isModLoaded("iris")) {
                IrisCompatibility.assignPipelines(LINES.pipeline(), FILLS.pipeline());
            }
        }

        private static final RenderType create(final String name, final RenderPipeline.Snippet snippet,
                                               @Nullable final RenderPipeline.Snippet oitSnippet) {
            final var pipeline = RenderPipelines.register(RenderPipeline.builder(snippet)
                    .withLocation(Identifier.fromNamespaceAndPath("darkutils", "pipeline/" + name))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false, 0.0F, 0.0F))
                    .build());
            final var setup = RenderSetup.builder(pipeline);
            // Improved Transparency requires registered stage pipelines for blended geometry.
            if (null != oitSnippet) {
                final var oit = OitPipelineSet.builder("darkutils_" + name, RenderPipeline.builder(oitSnippet))
                        .withoutDepthTest()
                        .build();
                setup.sortOnUpload().setOitPipelines(RenderPipelines.register(oit));
            }
            return RenderType.create("darkutils/" + name, setup.createRenderSetup());
        }
    }

    public static final void drawBlockOutlines(@NotNull final LevelRenderContext context,
                                                @NotNull final Map<ChatFormatting, BlockPos> positions) {
        final var camera = context.levelState().cameraRenderState.pos;
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), ThroughWalls.LINES, (pose, consumer) -> {
            final var local = new PoseStack.Pose();
            positions.forEach((formatting, pos) -> {
                final var color = RenderUtils.convertFormattingToOpaqueColor(formatting);
                local.set(pose);
                local.translate((float) (pos.getX() - camera.x), (float) (pos.getY() - camera.y), (float) (pos.getZ() - camera.z));
                Shapes.block().forAllEdges((x0, y0, z0, x1, y1, z1) -> {
                    final var nx = (float) (x1 - x0);
                    final var ny = (float) (y1 - y0);
                    final var nz = (float) (z1 - z0);
                    consumer.addVertex(local, (float) x0, (float) y0, (float) z0)
                            .setNormal(local, nx, ny, nz).setColor(color).setLineWidth(2.5F);
                    consumer.addVertex(local, (float) x1, (float) y1, (float) z1)
                            .setNormal(local, nx, ny, nz).setColor(color).setLineWidth(2.5F);
                });
            });
        });
    }

    public static final void drawFilledBlocks(@NotNull final LevelRenderContext context,
                                               @NotNull final List<BlockPos> positions, @NotNull final ChatFormatting formatting) {
        if (positions.isEmpty()) {
            return;
        }
        final var camera = context.levelState().cameraRenderState.pos;
        final var color = RenderUtils.convertFormattingToOpaqueColor(formatting);
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), ThroughWalls.FILLS, (pose, consumer) -> {
            for (final var pos : positions) {
                RenderUtils.emitFilledBox(pose, consumer, AABB.encapsulatingFullBlocks(pos, pos), camera, color);
            }
        });
    }

    @Nullable
    public static final AABB getBlockBoundingBox(@NotNull final BlockGetter level, @NotNull final BlockState state, @NotNull final BlockPos pos) {
        final var shape = state.getShape(level, pos);
        return shape.isEmpty() ? null : shape.bounds().move(pos);
    }

    /**
     * Submits one depth-tested batch. Null slots are skipped and the array must remain
     * unchanged until Minecraft executes the deferred geometry callback.
     */
    public static final void drawFilledBoxes(@NotNull final LevelRenderContext context, final AABB[] boxes, final int color) {
        final var camera = context.levelState().cameraRenderState.pos;
        // Vanilla's filled-box layer retains the depth offset and supplies OIT pipelines on 26.3.
        context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.debugFilledBox(), (pose, consumer) -> {
            for (final var box : boxes) {
                if (null != box) {
                    RenderUtils.emitFilledBox(pose, consumer, box, camera, color);
                }
            }
        });
    }

    private static final void vertex(@NotNull final PoseStack.Pose pose, @NotNull final VertexConsumer consumer,
                                     final int color, final float x, final float y, final float z) {
        consumer.addVertex(pose, x, y, z).setColor(color);
    }

    private static final void emitFilledBox(@NotNull final PoseStack.Pose pose, @NotNull final VertexConsumer consumer,
                                             @NotNull final AABB box, @NotNull final Vec3 camera, final int color) {
        final var x0 = (float) (box.minX - camera.x);
        final var y0 = (float) (box.minY - camera.y);
        final var z0 = (float) (box.minZ - camera.z);
        final var x1 = (float) (box.maxX - camera.x);
        final var y1 = (float) (box.maxY - camera.y);
        final var z1 = (float) (box.maxZ - camera.z);

        // The layer is double-sided, so opposite faces can share the same winding.
        for (var side = 0; side < 2; ++side) {
            final var x = 0 == side ? x0 : x1;
            final var y = 0 == side ? y0 : y1;
            final var z = 0 == side ? z0 : z1;
            RenderUtils.vertex(pose, consumer, color, x, y0, z0);
            RenderUtils.vertex(pose, consumer, color, x, y1, z0);
            RenderUtils.vertex(pose, consumer, color, x, y1, z1);
            RenderUtils.vertex(pose, consumer, color, x, y0, z1);

            RenderUtils.vertex(pose, consumer, color, x0, y, z0);
            RenderUtils.vertex(pose, consumer, color, x0, y, z1);
            RenderUtils.vertex(pose, consumer, color, x1, y, z1);
            RenderUtils.vertex(pose, consumer, color, x1, y, z0);

            RenderUtils.vertex(pose, consumer, color, x0, y0, z);
            RenderUtils.vertex(pose, consumer, color, x1, y0, z);
            RenderUtils.vertex(pose, consumer, color, x1, y1, z);
            RenderUtils.vertex(pose, consumer, color, x0, y1, z);
        }
    }

    /**
     * Checks if the current thread is not the render thread and returns true if so.
     * <p>
     * Typically used to re-schedule an action next tick to ensure thread-safety when called from external thread,
     * if you need to fail-fast and reject external thread call, use {@link RenderUtils#validateRenderThread()} instead.
     */
    public static final boolean isNotCallingFromRenderThread() {
        return !RenderSystem.isOnRenderThread();
    }

    /**
     * Checks if the current thread is not the render thread and throws {@link IllegalStateException} if so.
     */
    public static final void validateRenderThread() {
        if (RenderUtils.isNotCallingFromRenderThread()) {
            throw new IllegalStateException("unexpected caller thread with name: " + Thread.currentThread().getName() + ", expected: Render thread");
        }
    }

    public static final class RenderingText {
        @NotNull
        private String text;

        @NotNull
        private FormattedCharSequence orderedText;

        private int width;
        private boolean widthDirty = true;

        private RenderingText() {
            this("", RenderUtils.EMPTY_ORDERED_TEXT.get());
        }

        private RenderingText(@NotNull final String text, @NotNull final FormattedCharSequence orderedText) {
            super();

            this.text = text;
            this.orderedText = orderedText;
        }

        public final void setText(@NotNull final String newText) {
            if (this.text.equals(newText)) {
                return;
            }

            this.text = newText;
            this.orderedText = Component.nullToEmpty(newText).getVisualOrderText();

            this.widthDirty = true;
        }

        /**
         * Overrides shown text directly. Bypasses cache. The textual {@link #text} field will not be updated.
         * Use carefully, if you compile the {@link FormattedCharSequence} per frame it will reduce performance.
         *
         * @param newText The new shown text.
         */
        public final void setShownText(@NotNull final FormattedCharSequence newText) {
            this.orderedText = newText;
            this.widthDirty = true;
        }

        private final int getWidth() {
            if (this.widthDirty) {
                this.widthDirty = false;
                return this.width = Minecraft.getInstance().font.width(this.orderedText);
            }

            return this.width;
        }

        @Override
        public final String toString() {
            return "RenderingText{" +
                    "text='" + this.text + '\'' +
                    ", orderedText=" + this.orderedText +
                    ", width=" + this.width +
                    ", widthDirty=" + this.widthDirty +
                    '}';
        }
    }
}
