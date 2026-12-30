package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Backports 1.20.1 {@code ENTITY_DAMAGE} (freq 7) on player hurt and
 * {@code ENTITY_INTERACT} (freq 6) on accepted player-entity interactions.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityVibrationMixin {
    @Inject(
            method = "applyDamage",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;setHealth(F)V", shift = At.Shift.AFTER)
    )
    private void vanillaBackport$emitPlayerDamage(DamageSource source, float amount, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.world.isClient) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    GameEvent.ENTITY_DAMAGED,
                    self.getPos(),
                    GameEventContext.of(source.getAttacker())
            );
        }
    }

    @Inject(method = "interact", at = @At("RETURN"))
    private void vanillaBackport$emitEntityInteract(Entity entity, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.world.isClient && cir.getReturnValue().isAccepted()) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    GameEvent.MOB_INTERACT,
                    entity.getPos(),
                    GameEventContext.of(self)
            );
        }
    }
}
