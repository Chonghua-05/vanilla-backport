package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.util.math.Vec3d;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emits 1.20.1 {@code minecraft:teleport} (freq 14) from the pre-teleport
 * position when an Enderman teleports.
 */
@Mixin(EndermanEntity.class)
public abstract class EndermanEntityVibrationMixin {
    @Unique
    private Vec3d vanillaBackport$preTeleportPos;

    @Inject(method = "teleportTo(DDD)Z", at = @At("HEAD"))
    private void vanillaBackport$captureOrigin(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        this.vanillaBackport$preTeleportPos = ((EndermanEntity) (Object) this).getPos();
    }

    @Inject(method = "teleportTo(DDD)Z", at = @At("RETURN"))
    private void vanillaBackport$emitTeleport(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        EndermanEntity self = (EndermanEntity) (Object) this;
        Vec3d origin = this.vanillaBackport$preTeleportPos;
        this.vanillaBackport$preTeleportPos = null;
        if (cir.getReturnValueZ() && origin != null && !self.world.isClient) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.TELEPORT,
                    origin,
                    GameEventContext.of(self)
            );
        }
    }
}
