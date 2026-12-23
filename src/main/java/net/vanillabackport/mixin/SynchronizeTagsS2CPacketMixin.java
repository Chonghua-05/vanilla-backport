package net.vanillabackport.mixin;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.SynchronizeTagsS2CPacket;
import net.minecraft.tag.TagGroup;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;
import net.vanillabackport.network.TagFilter;
import net.vanillabackport.virtual.PacketWriteContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SynchronizeTagsS2CPacket.class)
public abstract class SynchronizeTagsS2CPacketMixin {
    @Shadow
    @Final
    private Map<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> groups;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeFiltered(PacketByteBuf buf, CallbackInfo ci) {
        if (!PacketWriteContext.isVanillaClient()) {
            return;
        }
        Map<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> filtered = TagFilter.filter(this.groups);
        // Same wire layout as PacketByteBuf.writeMap in the vanilla write method.
        buf.writeVarInt(filtered.size());
        for (Map.Entry<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> entry : filtered.entrySet()) {
            buf.writeIdentifier(entry.getKey().getValue());
            entry.getValue().writeBuf(buf);
        }
        ci.cancel();
    }
}
