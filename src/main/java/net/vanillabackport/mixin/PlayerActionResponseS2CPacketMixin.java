package net.vanillabackport.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.network.packet.s2c.play.PlayerActionResponseS2CPacket;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualBlockMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sent when the server acknowledges block breaking start/stop and carries a raw
 * block state id. Must be mapped for non-mod clients, otherwise mining mud or a
 * copper bulb in survival leaks a custom state id.
 */
@Mixin(PlayerActionResponseS2CPacket.class)
public abstract class PlayerActionResponseS2CPacketMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/Block;getRawIdFromState(Lnet/minecraft/block/BlockState;)I")
    )
    private int vanillaBackport$mapState(BlockState state) {
        BlockState actual = PacketWriteContext.isVanillaClient() ? VirtualBlockMapping.getClientBlockState(state) : state;
        return Block.getRawIdFromState(actual);
    }
}
