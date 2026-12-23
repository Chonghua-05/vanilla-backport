package net.vanillabackport.mixin;

import net.minecraft.item.Item;
import net.minecraft.network.packet.s2c.play.CooldownUpdateS2CPacket;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualItemMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CooldownUpdateS2CPacket.class)
public abstract class CooldownUpdateS2CPacketMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/Item;getRawId(Lnet/minecraft/item/Item;)I")
    )
    private int vanillaBackport$mapItem(Item item) {
        return PacketWriteContext.isVanillaClient() ? VirtualItemMapping.getClientRawItemId(item) : Item.getRawId(item);
    }
}
