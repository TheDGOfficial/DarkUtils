package gg.darkutils.mixin.visuals;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import gg.darkutils.config.DarkUtilsConfig;
import gg.darkutils.utils.LocationUtils;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
final class ItemStackMixin {
    private ItemStackMixin() {
        super();

        throw new UnsupportedOperationException("mixin class");
    }

    @ModifyExpressionValue(method = "addToTooltip", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/component/TooltipDisplay;shows(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private final boolean darkutils$showTooltipComponent(final boolean visible, @Local(argsOnly = true) @NotNull final DataComponentType<?> component) {
        return visible && !((component == DataComponents.ENCHANTMENTS || component == DataComponents.STORED_ENCHANTMENTS)
                && DarkUtilsConfig.INSTANCE.hideVanillaEnchantTooltip && LocationUtils.isInSkyblock());
    }
}
