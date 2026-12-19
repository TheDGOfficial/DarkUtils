package gg.darkutils.feat.dungeons;

import gg.darkutils.config.DarkUtilsConfig;
import gg.darkutils.utils.LocationUtils;
import gg.darkutils.utils.RenderUtils;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

public final class LightsDeviceHighlighter {
    // The six lever positions used for Skyblocker's optimal finish.
    private static final @NotNull BlockPos[] LEVERS = {
            new BlockPos(62, 136, 142), new BlockPos(58, 136, 142),
            new BlockPos(60, 135, 142), new BlockPos(60, 134, 142),
            new BlockPos(62, 133, 142), new BlockPos(58, 133, 142)
    };
    private static final AABB DEVICE_BOUNDS = AABB.encapsulatingFullBlocks(LEVERS[0], LEVERS[5]);
    private static final int RED = ARGB.color(0.75F, DyeColor.RED.getTextureDiffuseColor());
    private static final BlockState[] LAST_STATES = new BlockState[LEVERS.length];
    private static AABB[] boxes = new AABB[LEVERS.length];

    private LightsDeviceHighlighter() {
        super();

        throw new UnsupportedOperationException("static-only class");
    }

    public static final void init() {
        LevelRenderEvents.COLLECT_SUBMITS.register(LightsDeviceHighlighter::render);
    }

    private static final void render(@NotNull final LevelRenderContext context) {
        if (!DarkUtilsConfig.INSTANCE.highlightLightsDeviceOptimalFinish || !LocationUtils.isInDungeons()
                || !DungeonTimer.isOnDungeonFloor(7)
                || !DungeonTimer.isInBetweenPhases(DungeonTimer.DungeonPhase.BOSS_ENTRY, DungeonTimer.DungeonPhase.TERMINALS_CLEAR)) {
            return;
        }

        final var camera = context.levelState().cameraRenderState;
        if (!camera.cullFrustum.isVisible(DEVICE_BOUNDS)) {
            return;
        }

        final var level = Minecraft.getInstance().level;
        if (null == level) {
            return;
        }

        // All six positions share a chunk. Read live states so flips show up on the next frame.
        final var chunk = level.getChunkAt(LEVERS[0]);
        var current = boxes;
        var hasHighlights = false;
        for (var i = 0; i < LEVERS.length; ++i) {
            final var pos = LEVERS[i];
            final var state = chunk.getBlockState(pos);
            if (state != LAST_STATES[i]) {
                // Lever shapes depend only on state. Keep prior submissions immutable until rendered.
                if (current == boxes) {
                    current = boxes.clone();
                }
                current[i] = state.is(Blocks.LEVER) && !state.getValue(LeverBlock.POWERED)
                        ? RenderUtils.getBlockBoundingBox(level, state, pos) : null;
                LAST_STATES[i] = state;
            }
            hasHighlights |= null != current[i];
        }
        boxes = current;
        if (hasHighlights) {
            RenderUtils.drawFilledBoxes(context, current, RED);
        }
    }
}
