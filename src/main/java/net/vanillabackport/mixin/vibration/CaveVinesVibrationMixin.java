package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.CaveVines;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CaveVines.class)
public interface CaveVinesVibrationMixin {
    @Inject(method = "pickBerries", at = @At("RETURN"))
    private static void vanillaBackport$emitPickBerries(BlockState state, World world, BlockPos pos,
                                                        CallbackInfoReturnable<ActionResult> cir) {
        if (!world.isClient && cir.getReturnValue().isAccepted()) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(world.getBlockState(pos))
            );
        }
    }
}
