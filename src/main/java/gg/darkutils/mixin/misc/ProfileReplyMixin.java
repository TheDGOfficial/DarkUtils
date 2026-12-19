package gg.darkutils.mixin.misc;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import gg.darkutils.utils.SkyblockProfileUtils;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatListener.class)
final class ProfileReplyMixin {
    // Capture the original component before Fabric's HEAD hook. Nested messages get their own flag.
    @Inject(method = "handleSystemMessage", at = @At("HEAD"), order = 900)
    private final void darkutils$captureProfileReply(@NotNull final Component message, final boolean serverMessage,
                                                     @NotNull final CallbackInfo ci, @Share("darkutilsHideReply") @NotNull final LocalBooleanRef hide) {
        hide.set(serverMessage && SkyblockProfileUtils.consumeHiddenReply(message));
    }

    // Fabric has delivered GAME. Stop before vanilla displays, narrates or logs the reply.
    @Inject(method = "handleSystemMessage", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;guessChatUUID(Lnet/minecraft/network/chat/Component;)Ljava/util/UUID;"))
    private final void darkutils$hideProfileReply(@NotNull final CallbackInfo ci, @Share("darkutilsHideReply") @NotNull final LocalBooleanRef hide) {
        if (hide.get()) {
            ci.cancel();
        }
    }
}
