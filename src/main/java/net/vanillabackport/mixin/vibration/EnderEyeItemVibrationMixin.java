package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.EnderEyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderEyeItem.class)
public abstract class EnderEyeItemVibrationMixin {
    @Inject(method = "use", at = @At("RETURN"))
    private void vanillaBackport$emitEyeThrow(World world, PlayerEntity user, Hand hand,
                                              CallbackInfoReturnable<TypedActionResult<ItemStack>> cir) {
        if (!world.isClient && cir.getReturnValue().getResult().isAccepted()) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.PROJECTILE_SHOOT,
                    user.getPos(),
                    GameEventContext.of(user)
            );
        }
    }
}
