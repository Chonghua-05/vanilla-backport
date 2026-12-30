package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SaddleItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SaddleItem.class)
public abstract class SaddleItemVibrationMixin {
    @Inject(method = "useOnEntity", at = @At("RETURN"))
    private void vanillaBackport$emitSaddleEquip(ItemStack stack, PlayerEntity user, LivingEntity entity,
                                                 Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (!user.world.isClient && cir.getReturnValue().isAccepted()) {
            ((WorldGameEventExt) user.world).vanillaBackport$emitGameEvent(
                    GameEvent.EQUIP,
                    entity.getPos(),
                    GameEventContext.of(entity)
            );
        }
    }
}
