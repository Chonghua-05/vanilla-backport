package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.TurtleEggBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggBlockVibrationMixin {
    @Inject(method = "breakEgg", at = @At("TAIL"))
    private void vanillaBackport$emitBreakEgg(World world, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_DESTROY,
                    pos,
                    GameEventContext.of(state)
            );
        }
    }
}
