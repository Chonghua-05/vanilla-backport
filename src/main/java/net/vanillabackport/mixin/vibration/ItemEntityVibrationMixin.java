package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.vanillabackport.vibration.VanillaBackportTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In 1.20.1 dropped items in {@code #minecraft:dampens_vibrations} (wool AND
 * carpets) dampen vibrations, whereas 1.17.1 only checked wool.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityVibrationMixin {
    @Shadow
    public abstract ItemStack getStack();

    @Inject(method = "occludeVibrationSignals", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$dampenWoolAndCarpets(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(VanillaBackportTags.isDampeningItem(this.getStack()));
    }
}
