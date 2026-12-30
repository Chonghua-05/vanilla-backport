package net.vanillabackport.mixin.vibration;

import net.minecraft.block.AbstractSignBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.DaylightDetectorBlock;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emits 1.20.1 {@code BLOCK_CHANGE} (freq 11) on successful player interaction
 * with Daylight Detectors, Sweet Berry Bushes, Signs, and Jukeboxes.
 */
@Mixin({DaylightDetectorBlock.class, SweetBerryBushBlock.class, AbstractSignBlock.class, JukeboxBlock.class})
public abstract class BlockUseChangeVibrationMixin {
    @Inject(method = "onUse", at = @At("RETURN"))
    private void vanillaBackport$emitBlockUseChange(BlockState state, World world, BlockPos pos,
                                                    PlayerEntity player, Hand hand, BlockHitResult hit,
                                                    CallbackInfoReturnable<ActionResult> cir) {
        if (!world.isClient && cir.getReturnValue().isAccepted()) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(player, world.getBlockState(pos))
            );
        }
    }
}
