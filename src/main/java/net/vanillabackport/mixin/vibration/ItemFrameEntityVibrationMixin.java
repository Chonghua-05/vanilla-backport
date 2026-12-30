package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemFrameEntity.class)
public abstract class ItemFrameEntityVibrationMixin {
    @Inject(method = "interact", at = @At("RETURN"))
    private void vanillaBackport$emitInteractChange(PlayerEntity player, Hand hand,
                                                    CallbackInfoReturnable<ActionResult> cir) {
        ItemFrameEntity self = (ItemFrameEntity) (Object) this;
        if (!self.world.isClient && cir.getReturnValue().isAccepted()) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    self.getPos(),
                    GameEventContext.of(player)
            );
        }
    }

    @Inject(method = "damage", at = @At("RETURN"))
    private void vanillaBackport$emitDamageChange(DamageSource source, float amount,
                                                  CallbackInfoReturnable<Boolean> cir) {
        ItemFrameEntity self = (ItemFrameEntity) (Object) this;
        if (!self.world.isClient && cir.getReturnValueZ()) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    self.getPos(),
                    GameEventContext.of(source.getAttacker())
            );
        }
    }
}
