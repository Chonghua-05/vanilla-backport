package net.vanillabackport.mixin;

import net.minecraft.block.Block;
import net.minecraft.network.packet.s2c.play.BlockEventS2CPacket;
import net.minecraft.util.registry.DefaultedRegistry;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualBlockMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockEventS2CPacket.class)
public abstract class BlockEventS2CPacketMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/registry/DefaultedRegistry;getRawId(Ljava/lang/Object;)I")
    )
    private int vanillaBackport$mapBlock(DefaultedRegistry<Block> registry, Object block) {
        Block actual = (Block) block;
        if (PacketWriteContext.isVanillaClient()) {
            actual = VirtualBlockMapping.getClientBlock(actual);
        }
        return registry.getRawId(actual);
    }
}
