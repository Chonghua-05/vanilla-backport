package net.vanillabackport.mixin.vibration;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Attaches the broken {@link BlockState} to {@link Block#onBreak} so breaking
 * wool or carpets is silenced via {@code #minecraft:dampens_vibrations}.
 */
@Mixin(Block.class)
public abstract class BlockVibrationMixin {
    @Redirect(
            method = "onBreak",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;emitGameEvent(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/util/math/BlockPos;)V")
    )
    private void vanillaBackport$emitOnBreakWithState(World world, @Nullable Entity entity, GameEvent event, BlockPos pos,
                                                      World enclosingWorld, BlockPos enclosingPos,
                                                      BlockState state, PlayerEntity player) {
        ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                event,
                pos,
                GameEventContext.of(entity, state)
        );
    }
}
