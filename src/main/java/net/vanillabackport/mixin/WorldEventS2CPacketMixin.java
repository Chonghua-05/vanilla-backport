package net.vanillabackport.mixin;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualBlockMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * World event 2001 (block break particles/sound) carries a raw block state id in
 * its data field. Remap it for non-mod clients so breaking mud/copper bulb does
 * not leak a custom state id.
 */
@Mixin(WorldEventS2CPacket.class)
public abstract class WorldEventS2CPacketMixin {
    @Shadow
    @Final
    private int eventId;
    @Shadow
    @Final
    private BlockPos pos;
    @Shadow
    @Final
    private int data;
    @Shadow
    @Final
    private boolean global;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeMappedBreakEvent(PacketByteBuf buf, CallbackInfo ci) {
        if (PacketWriteContext.isVanillaClient() && this.eventId == 2001) {
            buf.writeInt(this.eventId);
            buf.writeBlockPos(this.pos);
            buf.writeInt(VirtualBlockMapping.getClientRawStateId(this.data));
            buf.writeBoolean(this.global);
            ci.cancel();
        }
    }
}
