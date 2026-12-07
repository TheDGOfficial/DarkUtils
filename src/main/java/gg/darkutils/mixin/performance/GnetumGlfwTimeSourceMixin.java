package gg.darkutils.mixin.performance;

import gg.darkutils.config.DarkUtilsConfig;
import gg.darkutils.feat.performance.Clocksource;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Overwrite;

@Pseudo
@Mixin(targets = "me.decce.gnetum.time.GlfwTimeSource")
final class GnetumGlfwTimeSourceMixin {
    private GnetumGlfwTimeSourceMixin() {
        super();

        throw new UnsupportedOperationException("mixin class");
    }

    @Overwrite
    public final double get() {
        return DarkUtilsConfig.INSTANCE.optimizeClocksource ? Clocksource.getSeconds() : GLFW.glfwGetTime();
    }

    @Overwrite
    public final long nanos() {
        return DarkUtilsConfig.INSTANCE.optimizeClocksource ? Clocksource.getNanos() : (long) (this.get() * 1_000_000_000L);
    }
}
