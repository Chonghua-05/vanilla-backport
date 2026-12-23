package net.vanillabackport.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PointedDripstoneBlock.class)
public interface PointedDripstoneBlockInvoker {
    @Invoker("isHeldByPointedDripstone")
    static boolean vanillaBackport$isHeldByPointedDripstone(BlockState state, WorldView world, BlockPos pos) {
        throw new AssertionError();
    }

    @Invoker("getTipPos")
    static BlockPos vanillaBackport$getTipPos(BlockState state, WorldAccess world, BlockPos pos, int maxSteps, boolean includeMerged) {
        throw new AssertionError();
    }
}
