package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.SnowGolemEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SnowGolemEntity.class)
public abstract class SnowGolemEntityVibrationMixin {
    @Redirect(
            method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)Z")
    )
    private boolean vanillaBackport$emitSnowTrailPlace(World world, BlockPos pos, BlockState state) {
        boolean placed = world.setBlockState(pos, state);
        if (placed && !world.isClient) {
            SnowGolemEntity self = (SnowGolemEntity) (Object) this;
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_PLACE,
                    pos,
                    GameEventContext.of(self, state)
            );
        }
        return placed;
    }
}
