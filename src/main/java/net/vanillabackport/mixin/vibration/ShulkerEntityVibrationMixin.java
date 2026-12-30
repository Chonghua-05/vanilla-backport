package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.mob.ShulkerEntity;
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
 * position when a Shulker teleports.
 */
@Mixin(ShulkerEntity.class)
public abstract class ShulkerEntityVibrationMixin {
    @Unique
    private Vec3d vanillaBackport$preTeleportPos;

    @Inject(method = "tryTeleport", at = @At("HEAD"))
    private void vanillaBackport$captureOrigin(CallbackInfoReturnable<Boolean> cir) {
        this.vanillaBackport$preTeleportPos = ((ShulkerEntity) (Object) this).getPos();
    }

    @Inject(method = "tryTeleport", at = @At("RETURN"))
    private void vanillaBackport$emitTeleport(CallbackInfoReturnable<Boolean> cir) {
        ShulkerEntity self = (ShulkerEntity) (Object) this;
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
