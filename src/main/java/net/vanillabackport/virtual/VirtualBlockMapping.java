package net.vanillabackport.virtual;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

/**
 * Central block-state disguise mapping and helpers.
 */
public final class VirtualBlockMapping {
    private VirtualBlockMapping() {
    }

    public static boolean isVirtual(BlockState state) {
        return state != null && state.getBlock() instanceof ServerVirtualBlock;
    }

    public static boolean isVirtual(Block block) {
        return block instanceof ServerVirtualBlock;
    }

    /**
     * Returns the state to put on the wire for a non-mod client. Vanilla states
     * are returned unchanged, so this is safe to call unconditionally.
     */
    public static BlockState getClientBlockState(BlockState serverState) {
        if (serverState == null) {
            return null;
        }
        Block block = serverState.getBlock();
        if (block instanceof ServerVirtualBlock) {
            return ((ServerVirtualBlock) block).getClientBlockState(serverState);
        }
        return serverState;
    }

    /**
     * Remaps a raw {@link Block#STATE_IDS} id if it refers to a virtual block.
     */
    public static int getClientRawStateId(int serverRawStateId) {
        if (serverRawStateId < 0 || serverRawStateId >= Block.STATE_IDS.size()) {
            return serverRawStateId;
        }
        BlockState state = Block.STATE_IDS.get(serverRawStateId);
        if (state == null) {
            return serverRawStateId;
        }
        BlockState mapped = getClientBlockState(state);
        if (mapped == state) {
            return serverRawStateId;
        }
        return Block.getRawIdFromState(mapped);
    }

    /**
     * Remaps a raw {@link net.minecraft.util.registry.Registry#BLOCK} id.
     */
    public static Block getClientBlock(Block serverBlock) {
        if (serverBlock instanceof ServerVirtualBlock) {
            return getClientBlockState(serverBlock.getDefaultState()).getBlock();
        }
        return serverBlock;
    }
}
