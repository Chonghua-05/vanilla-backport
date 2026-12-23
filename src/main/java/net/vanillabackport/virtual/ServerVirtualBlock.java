package net.vanillabackport.virtual;

import net.minecraft.block.BlockState;

/**
 * Implemented by blocks that physically exist on the server under their real
 * {@code minecraft:} identity, but must be represented by a vanilla block state
 * when sent to clients that do not have this mod installed.
 */
public interface ServerVirtualBlock {
    /**
     * @param serverState the real state stored in the server world
     * @return a pure-vanilla 1.17.1 state used as the wire representation
     */
    BlockState getClientBlockState(BlockState serverState);
}
