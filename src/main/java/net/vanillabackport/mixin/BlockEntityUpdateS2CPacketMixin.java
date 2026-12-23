package net.vanillabackport.mixin;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.vanillabackport.network.VirtualNbtMapper;
import net.vanillabackport.virtual.PacketWriteContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockEntityUpdateS2CPacket.class)
public abstract class BlockEntityUpdateS2CPacketMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketByteBuf;writeNbt(Lnet/minecraft/nbt/NbtCompound;)Lnet/minecraft/network/PacketByteBuf;")
    )
    private PacketByteBuf vanillaBackport$writeMappedNbt(PacketByteBuf buf, NbtCompound nbt) {
        NbtCompound actual = PacketWriteContext.isVanillaClient() ? VirtualNbtMapper.mapBlockEntityNbt(nbt) : nbt;
        return buf.writeNbt(actual);
    }
}
