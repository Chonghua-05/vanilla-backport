package net.vanillabackport.mixin;

import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ThreadedAnvilChunkStorage;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;
import net.vanillabackport.network.ChunkPacketMapper;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * In 1.17.1 the ChunkDataS2CPacket bytes are built in the constructor and the
 * same Packet[] (packets[0]) is shared between every player in a send batch.
 * We therefore never overwrite packets[0]:
 *   - mod clients receive packets[0] (real server states);
 *   - non-mod clients receive a separately built vanilla-mapped packet.
 * The fallback packet is cached by the identity of the real chunk packet
 * (one real packet object = one send batch), so it can never leak into the
 * real packet cache and never goes stale across batches.
 *
 * <p>Uses only standard Sponge Mixin @Redirect (no MixinExtras @Local).
 */
@Mixin(ThreadedAnvilChunkStorage.class)
public abstract class ThreadedAnvilChunkStorageMixin {
    @Unique
    private Packet<?> vanillaBackport$lastRealChunkPacket;
    @Unique
    private ChunkDataS2CPacket vanillaBackport$fallbackPacket;

    @Redirect(
            method = "sendChunkDataPackets",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerPlayerEntity;sendInitialChunkPackets(Lnet/minecraft/util/math/ChunkPos;Lnet/minecraft/network/Packet;Lnet/minecraft/network/Packet;)V")
    )
    private void vanillaBackport$sendChunkPacket(ServerPlayerEntity player, ChunkPos pos, Packet<?> chunkPacket, Packet<?> lightPacket,
                                                 ServerPlayerEntity enclosingPlayer, Packet<?>[] packets, WorldChunk chunk) {
        Packet<?> actualChunkPacket = chunkPacket;
        if (!VanillaBackportHandshake.hasClientMod(player.networkHandler.getConnection())) {
            if (this.vanillaBackport$lastRealChunkPacket != chunkPacket || this.vanillaBackport$fallbackPacket == null) {
                ChunkDataS2CPacket realChunkPacket = chunkPacket instanceof ChunkDataS2CPacket ? (ChunkDataS2CPacket) chunkPacket : null;
                this.vanillaBackport$fallbackPacket = ChunkPacketMapper.createFallbackPacket(chunk, realChunkPacket);
                this.vanillaBackport$lastRealChunkPacket = chunkPacket;
            }
            actualChunkPacket = this.vanillaBackport$fallbackPacket;
        }
        player.sendInitialChunkPackets(pos, actualChunkPacket, lightPacket);
    }
}
