package net.vanillabackport.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.PacketEncoder;
import net.vanillabackport.network.VanillaBackportHandshake;
import net.vanillabackport.virtual.PacketWriteContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Binds the per-connection "non-mod client" flag to a ThreadLocal immediately
 * around {@code Packet.write}, and always clears it in a finally block.
 * Outbound client packets (SERVERBOUND) are never treated as vanilla-disguised.
 *
 * <p>Implemented with standard Sponge Mixin annotations only (no MixinExtras),
 * so the mod runs on Fabric Loader 0.14.x as well.
 */
@Mixin(PacketEncoder.class)
public abstract class PacketEncoderMixin {
    @Unique
    private static final ThreadLocal<Boolean> vanillaBackport$currentVanillaClient = new ThreadLocal<>();

    @Shadow
    @Final
    private NetworkSide side;

    /**
     * PacketEncoder.encode starts by reading the current NetworkState through
     * ctx.channel(). Capture the channel-derived vanilla flag there.
     */
    @Redirect(
            method = "encode(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;Lio/netty/buffer/ByteBuf;)V",
            at = @At(value = "INVOKE", target = "Lio/netty/channel/ChannelHandlerContext;channel()Lio/netty/channel/Channel;")
    )
    private Channel vanillaBackport$captureChannel(ChannelHandlerContext context) {
        Channel channel = context.channel();
        boolean vanillaClient = this.side == NetworkSide.CLIENTBOUND
                && !VanillaBackportHandshake.hasClientMod(channel);
        vanillaBackport$currentVanillaClient.set(vanillaClient);
        return channel;
    }

    @Redirect(
            method = "encode(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;Lio/netty/buffer/ByteBuf;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Packet;write(Lnet/minecraft/network/PacketByteBuf;)V")
    )
    private void vanillaBackport$writeWithContext(Packet<?> packet, PacketByteBuf buf) {
        boolean vanillaClient = Boolean.TRUE.equals(vanillaBackport$currentVanillaClient.get());
        PacketWriteContext.enter(vanillaClient);
        try {
            packet.write(buf);
        } finally {
            PacketWriteContext.exit();
            vanillaBackport$currentVanillaClient.remove();
        }
    }

    @Inject(
            method = "encode(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;Lio/netty/buffer/ByteBuf;)V",
            at = @At("RETURN")
    )
    private void vanillaBackport$clearCapturedChannel(ChannelHandlerContext context, Packet<?> packet, io.netty.buffer.ByteBuf buf, CallbackInfo ci) {
        vanillaBackport$currentVanillaClient.remove();
    }
}
