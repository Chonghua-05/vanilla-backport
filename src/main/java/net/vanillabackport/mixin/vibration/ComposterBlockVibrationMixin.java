package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.ComposterBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ComposterBlock.class)
public abstract class ComposterBlockVibrationMixin {
    @Inject(method = "emptyFullComposter", at = @At("RETURN"))
    private static void vanillaBackport$emitEmpty(BlockState state, World world, BlockPos pos,
                                                  CallbackInfoReturnable<BlockState> cir) {
        if (!world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(cir.getReturnValue())
            );
        }
    }

    @Inject(method = "addToComposter", at = @At("RETURN"))
    private static void vanillaBackport$emitAdd(BlockState state, WorldAccess world, BlockPos pos, ItemStack item,
                                                CallbackInfoReturnable<BlockState> cir) {
        if (world instanceof World && !((World) world).isClient && cir.getReturnValue() != state) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(cir.getReturnValue())
            );
        }
    }
}
