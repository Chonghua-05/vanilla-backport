package net.vanillabackport.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.vanillabackport.virtual.ServerVirtualBlock;

/**
 * minecraft:mud.
 *
 * <p>Collision is a static 14/16-high cuboid. We intentionally do NOT override
 * {@code hasDynamicBounds()} / call {@code dynamicBounds()}: the shape does not
 * depend on the world, so Lithium's ShapeCache stays fully effective and we do
 * not pay dynamic-shape lookups for every entity move. Outline, sides and camera
 * shapes remain a full cube to match modern vanilla attachment / redstone /
 * hopper / raycast behaviour.
 */
public class MudBlock extends Block implements ServerVirtualBlock {
    private static final VoxelShape COLLISION_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public MudBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.fullCube();
    }

    @Override
    public VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.fullCube();
    }

    @Override
    public VoxelShape getCameraCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.fullCube();
    }

    @Override
    public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
        return false;
    }

    @Override
    public float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 0.2F;
    }

    @Override
    public BlockState getClientBlockState(BlockState serverState) {
        return Blocks.GRAY_CONCRETE_POWDER.getDefaultState();
    }
}
