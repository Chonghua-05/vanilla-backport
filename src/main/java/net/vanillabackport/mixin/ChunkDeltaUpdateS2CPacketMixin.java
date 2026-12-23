package net.vanillabackport.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualBlockMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChunkDeltaUpdateS2CPacket.class)
public abstract class ChunkDeltaUpdateS2CPacketMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getRawIdFromState(Lnet/minecraft/block/BlockState;)I")
    )
    private int vanillaBackport$mapState(BlockState state) {
        BlockState actual = PacketWriteContext.isVanillaClient() ? VirtualBlockMapping.getClientBlockState(state) : state;
        return Block.getRawIdFromState(actual);
    }
}
