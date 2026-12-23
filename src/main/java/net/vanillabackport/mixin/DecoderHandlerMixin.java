package net.vanillabackport.mixin;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.DecoderHandler;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.NetworkState;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Drops late/duplicate LoginQueryResponseC2SPacket frames that were still in
 * flight when the login handler timed out and switched the connection to PLAY.
 * Serverbound play packet 0x02 (Update Difficulty) would otherwise try to decode
 * our magic query id as an enum ordinal and crash/disconnect the client.
 *
 * <p>The filter is armed only for our exact magic query id and self-expires
 * after a short grace window, so legitimate play packets are unaffected.
 */
@Mixin(DecoderHandler.class)
public abstract class DecoderHandlerMixin {
    @Shadow
    @Final
    private NetworkSide side;

    @Inject(method = "decode", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$dropLateLoginQueryResponse(ChannelHandlerContext ctx, ByteBuf in, List<Object> out, CallbackInfo ci) {
        if (this.side != NetworkSide.SERVERBOUND) {
            return;
        }
        Integer expectedQueryId = ctx.channel().attr(VanillaBackportHandshake.LATE_LOGIN_QUERY_ID).get();
        if (expectedQueryId == null) {
            return;
        }
        NetworkState state = ctx.channel().attr(ClientConnection.PROTOCOL_ATTRIBUTE_KEY).get();
        if (state != NetworkState.PLAY) {
            return;
        }
        if (isMatchingLateLoginResponse(in, expectedQueryId)) {
            // Consume the entire frame so ByteToMessageDecoder makes progress.
            in.skipBytes(in.readableBytes());
            ci.cancel();
        }
    }

    private static boolean isMatchingLateLoginResponse(ByteBuf in, int expectedQueryId) {
        int index = in.readerIndex();
        int end = in.writerIndex();
        int[] value = new int[1];

        int next = readVarIntAt(in, index, end, value);
        if (next < 0 || value[0] != 0x02) {
            return false;
        }
        next = readVarIntAt(in, next, end, value);
        return next >= 0 && value[0] == expectedQueryId;
    }

    /** Reads a VarInt without modifying readerIndex; returns next index or -1. */
    private static int readVarIntAt(ByteBuf in, int index, int end, int[] out) {
        int result = 0;
        int shift = 0;
        for (int i = 0; i < 5; i++) {
            if (index >= end) {
                return -1;
            }
            int b = in.getUnsignedByte(index++);
            result |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                out[0] = result;
                return index;
            }
            shift += 7;
        }
        return -1;
    }
}
