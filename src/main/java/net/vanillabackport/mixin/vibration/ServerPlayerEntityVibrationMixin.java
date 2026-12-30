package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link ServerPlayerEntity#onDeath} does not call {@code super.onDeath}, so
 * 1.20.1 emits {@code ENTITY_DIE} explicitly at the start of {@code onDeath}.
 */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityVibrationMixin {
    @Inject(method = "onDeath", at = @At("HEAD"))
    private void vanillaBackport$emitPlayerDie(DamageSource source, CallbackInfo ci) {
        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                GameEvent.ENTITY_KILLED,
                self.getPos(),
                GameEventContext.of(self)
        );
    }
}
