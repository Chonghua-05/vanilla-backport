package net.vanillabackport.mixin;

import io.netty.buffer.Unpooled;
import net.minecraft.client.network.ClientLoginNetworkHandler;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.c2s.login.LoginQueryResponseC2SPacket;
import net.minecraft.network.packet.s2c.login.LoginQueryRequestS2CPacket;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client-only: answers the server's vanilla_backport:handshake login query.
 * All other login queries keep vanilla's default null response.
 */
@Mixin(ClientLoginNetworkHandler.class)
public abstract class ClientLoginNetworkHandlerMixin {
    @Shadow
    @Final
    private ClientConnection connection;

    @Inject(method = "onQueryRequest", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$onQueryRequest(LoginQueryRequestS2CPacket packet, CallbackInfo ci) {
        if (!VanillaBackportHandshake.CHANNEL.equals(packet.getChannel())) {
            return;
        }
        PacketByteBuf requestPayload = packet.getPayload();
        if (requestPayload != null && requestPayload.refCnt() > 0) {
            requestPayload.release();
        }
        PacketByteBuf payload = new PacketByteBuf(Unpooled.buffer());
        payload.writeVarInt(VanillaBackportHandshake.PROTOCOL_VERSION);
        payload.writeString(VanillaBackportHandshake.MOD_VERSION, 64);
        this.connection.send(new LoginQueryResponseC2SPacket(packet.getQueryId(), payload));
        ci.cancel();
    }
}
