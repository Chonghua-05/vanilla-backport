package net.vanillabackport.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.vanillabackport.block.VanillaBackportBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backports the modern vanilla mud -> clay dripstone conversion to 1.17.1:
 * mud sits on top of the block that holds a stalactite (one supporting block
 * between the mud and the topmost dripstone block). When that topmost
 * dripstone block is random-ticked with the vanilla 45/256 chance, the mud
 * turns into clay, entities are pushed up, and world event 1504 plays the
 * dripping particles at the stalactite tip. Nether (ultrawarm) dimensions do
 * not convert.
 */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneBlockMixin {
    @Unique
    private static final float vanillaBackport$WATER_DRIP_CHANCE = 0.17578125F; // 45 / 256

    @Inject(method = "dripTick", at = @At("HEAD"), cancellable = true)
    private static void vanillaBackport$dripTickMudConversion(BlockState state, ServerWorld world, BlockPos pos,
                                                               float dripChance, CallbackInfo ci) {
        // Same early-out guard as vanilla dripTick.
        if (dripChance > vanillaBackport$WATER_DRIP_CHANCE) {
            return;
        }
        // Only the topmost downward-pointing stalactite block may trigger this.
        if (!PointedDripstoneBlockInvoker.vanillaBackport$isHeldByPointedDripstone(state, world, pos)) {
            return;
        }
        // pos = topmost dripstone, pos.up() = supporting block, pos.up(2) = mud source.
        BlockPos sourcePos = pos.up(2);
        BlockState sourceState = world.getBlockState(sourcePos);
        if (!sourceState.isOf(VanillaBackportBlocks.MUD)) {
            return;
        }
        // From here on, 1.17.1's fluid-only dripTick would do nothing for mud anyway.
        ci.cancel();

        if (world.getDimension().isUltrawarm()) {
            return;
        }
        if (dripChance >= vanillaBackport$WATER_DRIP_CHANCE) {
            return;
        }
        BlockPos tipPos = PointedDripstoneBlockInvoker.vanillaBackport$getTipPos(state, world, pos, 11, false);
        if (tipPos == null) {
            return;
        }

        BlockState clayState = Blocks.CLAY.getDefaultState();
        world.setBlockState(sourcePos, clayState, Block.NOTIFY_ALL);
        Block.pushEntitiesUpBeforeBlockChange(sourceState, clayState, world, sourcePos);
        // Dripping water particles at the dripstone tip, same event as modern vanilla.
        world.syncWorldEvent(1504, tipPos, 0);
    }
}
