package net.vanillabackport.mixin;

import io.netty.buffer.Unpooled;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.c2s.login.LoginQueryResponseC2SPacket;
import net.minecraft.network.packet.s2c.login.LoginQueryRequestS2CPacket;
import net.minecraft.server.network.ServerLoginNetworkHandler;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sends a vanilla LoginQueryRequest right before the player would be accepted,
 * and waits (bounded) for a LoginQueryResponse. Vanilla 1.17.1 clients reply
 * with a null payload; Via clients may not reply at all. Both simply time out
 * or answer null and stay on the non-mod packet track.
 *
 * <p>Race hardening:
 *  - query ids use a high-distinctiveness magic range (never 0/1);
 *  - duplicate or late responses matching our query id are consumed and ignored
 *    (the first response/timeout decides the result exactly once);
 *  - after the connection switches to PLAY, DecoderHandlerMixin drops any
 *    in-flight LoginQueryResponse frame for a short grace window.
 */
@Mixin(ServerLoginNetworkHandler.class)
public abstract class ServerLoginNetworkHandlerMixin {
    @Shadow
    @Final
    private ClientConnection connection;

    @Unique
    private volatile boolean vanillaBackport$handshakeStarted;
    @Unique
    private volatile boolean vanillaBackport$handshakeDone;
    @Unique
    private volatile int vanillaBackport$handshakeQueryId = -1;
    @Unique
    private int vanillaBackport$handshakeTicks;
    @Unique
    private boolean vanillaBackport$lateFilterInstalled;

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerLoginNetworkHandler;acceptPlayer()V")
    )
    private void vanillaBackport$acceptWithHandshake(ServerLoginNetworkHandler handler) {
        boolean shouldSendQuery = false;
        int queryIdToSend = -1;
        synchronized (this) {
            if (!this.vanillaBackport$handshakeStarted) {
                this.vanillaBackport$handshakeStarted = true;
                this.vanillaBackport$handshakeTicks = 0;
                this.vanillaBackport$handshakeQueryId = VanillaBackportHandshake.createQueryId();
                queryIdToSend = this.vanillaBackport$handshakeQueryId;
                shouldSendQuery = true;
            } else if (!this.vanillaBackport$handshakeDone) {
                this.vanillaBackport$handshakeTicks++;
                if (this.vanillaBackport$handshakeTicks < VanillaBackportHandshake.RESPONSE_TIMEOUT_TICKS) {
                    return;
                }
                // Timeout: treat as vanilla / Via client and continue login.
                this.vanillaBackport$handshakeDone = true;
                VanillaBackportHandshake.markClientMod(this.connection, false);
            }
        }

        if (shouldSendQuery) {
            PacketByteBuf payload = new PacketByteBuf(Unpooled.buffer());
            payload.writeVarInt(VanillaBackportHandshake.PROTOCOL_VERSION);
            this.connection.send(new LoginQueryRequestS2CPacket(
                    queryIdToSend,
                    VanillaBackportHandshake.CHANNEL,
                    payload
            ));
            return;
        }

        if (!this.vanillaBackport$lateFilterInstalled) {
            this.vanillaBackport$lateFilterInstalled = true;
            VanillaBackportHandshake.expectLateLoginResponse(this.connection, this.vanillaBackport$handshakeQueryId);
        }
        handler.acceptPlayer();
    }

    @Inject(method = "onQueryResponse", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$onQueryResponse(LoginQueryResponseC2SPacket packet, CallbackInfo ci) {
        if (!this.vanillaBackport$handshakeStarted || packet.getQueryId() != this.vanillaBackport$handshakeQueryId) {
            // Not our query: keep vanilla behaviour (vanilla disconnects on unexpected responses).
            return;
        }

        boolean alreadyDone;
        synchronized (this) {
            alreadyDone = this.vanillaBackport$handshakeDone;
        }

        PacketByteBuf response = packet.getResponse();
        boolean hasClientMod = false;
        if (response != null) {
            if (!alreadyDone) {
                try {
                    int protocol = response.readVarInt();
                    if (response.isReadable()) {
                        response.readString(64);
                    }
                    hasClientMod = protocol == VanillaBackportHandshake.PROTOCOL_VERSION;
                } catch (Exception ignored) {
                    hasClientMod = false;
                }
            }
            if (response.refCnt() > 0) {
                response.release();
            }
        }

        synchronized (this) {
            if (!this.vanillaBackport$handshakeDone) {
                this.vanillaBackport$handshakeDone = true;
                VanillaBackportHandshake.markClientMod(this.connection, hasClientMod);
            }
            // Otherwise: duplicate or late response. Consume it silently; the
            // first response (or timeout) already decided the connection's track.
        }
        ci.cancel();
    }
}
