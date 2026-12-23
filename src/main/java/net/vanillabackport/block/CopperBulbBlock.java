package net.vanillabackport.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.vanillabackport.config.VanillaBackportConfig;
import net.vanillabackport.virtual.ServerVirtualBlock;

import java.util.Random;

/**
 * minecraft:copper_bulb (unoxidized, unwaxed, single-block variant).
 *
 * <p>Redstone T flip-flop: every rising edge of redstone power toggles LIT,
 * while POWERED tracks the current input level so the falling edge only resets
 * POWERED. Comparator output equals 15 when lit, 0 otherwise.
 */
public class CopperBulbBlock extends Block implements ServerVirtualBlock {
    public static final BooleanProperty LIT = Properties.LIT;
    public static final BooleanProperty POWERED = Properties.POWERED;

    public CopperBulbBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(LIT, false).with(POWERED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWERED);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!oldState.isOf(state.getBlock()) && world instanceof ServerWorld) {
            if (VanillaBackportConfig.isCopperBulbOneTickDelay()) {
                if (world.isReceivingRedstonePower(pos) != state.get(POWERED)) {
                    world.getBlockTickScheduler().schedule(pos, this, 1);
                }
            } else {
                this.update(state, (ServerWorld) world, pos);
            }
        }
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block block, BlockPos fromPos, boolean notify) {
        if (!(world instanceof ServerWorld)) {
            return;
        }
        if (VanillaBackportConfig.isCopperBulbOneTickDelay()) {
            boolean hasPower = world.isReceivingRedstonePower(pos);
            if (hasPower != state.get(POWERED)) {
                world.getBlockTickScheduler().schedule(pos, this, 1);
            }
        } else {
            this.update(state, (ServerWorld) world, pos);
        }
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        this.update(state, world, pos);
    }

    private void update(BlockState state, ServerWorld world, BlockPos pos) {
        boolean hasPower = world.isReceivingRedstonePower(pos);
        if (hasPower == state.get(POWERED)) {
            return;
        }
        BlockState newState = state;
        if (hasPower && !state.get(POWERED)) {
            // Rising edge: toggle the lamp and play the vanilla lever click sound.
            newState = newState.cycle(LIT);
            float pitch = newState.get(LIT) ? 0.6F : 0.5F;
            world.playSound((PlayerEntity) null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F, pitch);
        }
        newState = newState.with(POWERED, hasPower);
        world.setBlockState(pos, newState, Block.NOTIFY_ALL);
        world.updateComparators(pos, this);
    }

    @Override
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return state.get(LIT) ? 15 : 0;
    }

    @Override
    public BlockState getClientBlockState(BlockState serverState) {
        if (serverState.get(LIT)) {
            return Blocks.REDSTONE_LAMP.getDefaultState().with(Properties.LIT, true);
        }
        return Blocks.CUT_COPPER.getDefaultState();
    }
}
