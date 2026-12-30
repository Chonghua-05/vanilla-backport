package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.PowderSnowBucketItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PowderSnowBucketItem.class)
public abstract class PowderSnowBucketItemVibrationMixin {
    @Inject(method = "placeFluid", at = @At("RETURN"))
    private void vanillaBackport$emitPowderSnowPlace(@Nullable PlayerEntity player, World world,
                                                     BlockPos pos, @Nullable BlockHitResult hitResult,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (!world.isClient && cir.getReturnValueZ()) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.FLUID_PLACE,
                    pos,
                    GameEventContext.of(player)
            );
        }
    }
}
