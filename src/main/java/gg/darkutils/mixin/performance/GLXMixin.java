package gg.darkutils.mixin.performance;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.GLX;
import gg.darkutils.DarkUtils;
import gg.darkutils.config.DarkUtilsConfig;
import gg.darkutils.feat.performance.Clocksource;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.LongSupplier;

@Mixin(GLX.class)
final class GLXMixin {
    private GLXMixin() {
        super();

        throw new UnsupportedOperationException("mixin class");
    }

    @Redirect(method = "_initGlfw", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwInitHint(II)V"))
    private static final void darkutils$onInitGlfw$onGlfwInitHint$preferWaylandIfEnabled(final int hint, final int value) {
        if (GLFW.GLFW_PLATFORM == hint && GLFW.GLFW_PLATFORM_X11 == value) {
            if (DarkUtilsConfig.INSTANCE.preferWayland && DarkUtils.shouldPreferWayland()) {
                DarkUtils.info("@fileName@", "Requesting GLFW native Wayland backend with glfwInitHint over the default XWayland backend. If your game crashes here, disable the Prefer Wayland option from config manually.");
                GLFW.glfwInitHint(GLFW.GLFW_PLATFORM, GLFW.GLFW_PLATFORM_WAYLAND);
                return;
            }
        }

        GLFW.glfwInitHint(hint, value);
    }

    @ModifyReturnValue(method = "_initGlfw", at = @At("RETURN"))
    @NotNull
    private static final LongSupplier darkutils$optimizeClocksourceIfEnabled(@NotNull final LongSupplier original) {
        return () -> DarkUtilsConfig.INSTANCE.optimizeClocksource ? Clocksource.getNanos() : original.getAsLong();
    }
}
