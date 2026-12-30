package net.vanillabackport.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.vanillabackport.block.entity.CalibratedSculkSensorBlockEntity;
import net.vanillabackport.block.entity.VanillaBackportBlockEntities;
import net.vanillabackport.network.CalibratedSensorVisualTracker;
import net.vanillabackport.vibration.SculkSensorBlockExt;
import net.vanillabackport.virtual.ServerVirtualBlock;
import org.jetbrains.annotations.Nullable;

/**
 * Exact 1.20.1 {@code minecraft:calibrated_sculk_sensor} block implementation:
 * <ul>
 *   <li>16-block listening radius;</li>
 *   <li>10gt active + 10gt cooldown (20gt total cycle);</li>
 *   <li>{@link #FACING} = {@link Properties#HORIZONTAL_FACING} (amethyst redstone
 *       calibration input is on {@code FACING.getOpposite()});</li>
 *   <li>Suppresses weak redstone output on the input face while keeping upward
 *       side-less output and downward strong power;</li>
 *   <li>Disguised as vanilla {@link Blocks#SCULK_SENSOR} (same phase, power,
 *       waterlogged state) plus lightweight packet-only amethyst crystal marker
 *       on non-mod / ViaVersion clients.</li>
 * </ul>
 */
public class CalibratedSculkSensorBlock extends SculkSensorBlock implements ServerVirtualBlock {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    public CalibratedSculkSensorBlock(Settings settings) {
        super(settings, 16);
        this.setDefaultState(this.getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    @Nullable
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CalibratedSculkSensorBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (!world.isClient) {
            return checkType(type, VanillaBackportBlockEntities.CALIBRATED_SCULK_SENSOR, CalibratedSculkSensorBlockEntity::tick);
        }
        return null;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return super.getPlacementState(ctx).with(FACING, ctx.getPlayerFacing());
    }

    @Override
    public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return direction != state.get(FACING) ? super.getWeakRedstonePower(state, world, pos, direction) : 0;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    public int vanillaBackport$getActiveTicks() {
        return 10;
    }

    @Override
    public void onStacksDropped(BlockState state, ServerWorld world, BlockPos pos, ItemStack stack) {
        super.onStacksDropped(state, world, pos, stack);
        if (EnchantmentHelper.getLevel(Enchantments.SILK_TOUCH, stack) == 0) {
            this.dropExperience(world, pos, 5);
        }
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && world instanceof ServerWorld) {
            if (!oldState.isOf(this) || oldState.get(FACING) != state.get(FACING)) {
                CalibratedSensorVisualTracker.onBlockAddedOrRotated((ServerWorld) world, pos, state);
            }
        }
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!world.isClient && world instanceof ServerWorld && !state.isOf(newState.getBlock())) {
            CalibratedSensorVisualTracker.onBlockRemoved((ServerWorld) world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public BlockState getClientBlockState(BlockState serverState) {
        return Blocks.SCULK_SENSOR.getDefaultState()
                .with(SCULK_SENSOR_PHASE, serverState.get(SCULK_SENSOR_PHASE))
                .with(POWER, serverState.get(POWER))
                .with(WATERLOGGED, serverState.get(WATERLOGGED));
    }
}
