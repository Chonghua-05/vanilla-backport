package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ChorusFruitItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Emits 1.20.1 {@code minecraft:teleport} (freq 14) from the pre-teleport
 * position when Chorus Fruit teleports a living entity.
 */
@Mixin(ChorusFruitItem.class)
public abstract class ChorusFruitItemVibrationMixin {
    @Redirect(
            method = "finishUsing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;teleport(DDDZ)Z")
    )
    private boolean vanillaBackport$emitChorusTeleport(LivingEntity user, double x, double y, double z, boolean particleEffects,
                                                       ItemStack stack, World world, LivingEntity enclosingUser) {
        Vec3d origin = user.getPos();
        boolean teleported = user.teleport(x, y, z, particleEffects);
        if (teleported && !world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.TELEPORT,
                    origin,
                    GameEventContext.of(user)
            );
        }
        return teleported;
    }
}
