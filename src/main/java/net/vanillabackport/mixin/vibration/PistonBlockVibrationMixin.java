package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.PistonBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Emits 1.20.1 {@code BLOCK_DESTROY} (freq 12, with affected block state so
 * wool/carpets remain silenced) when a piston breaks a block during movement.
 */
@Mixin(PistonBlock.class)
public abstract class PistonBlockVibrationMixin {
    @Redirect(
            method = "move",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z",
                    ordinal = 1
            )
    )
    private boolean vanillaBackport$emitPistonDestroy(World world, BlockPos pos, BlockState airState, int flags) {
        BlockState destroyed = world.getBlockState(pos);
        boolean changed = world.setBlockState(pos, airState, flags);
        if (!world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_DESTROY,
                    pos,
                    GameEventContext.of(destroyed)
            );
        }
        return changed;
    }
}
