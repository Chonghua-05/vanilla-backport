package net.vanillabackport.network;

import io.netty.buffer.Unpooled;
import net.minecraft.block.BlockState;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.vanillabackport.mixin.ChunkDataS2CPacketAccessor;
import net.vanillabackport.virtual.VirtualBlockMapping;

/**
 * Builds a chunk data packet containing only vanilla 1.17.1 block states for
 * clients without this mod. The real packet is never mutated.
 *
 * <p>1.17.1 serializes chunk sections inside the {@link ChunkDataS2CPacket}
 * constructor. We let the vanilla constructor produce heightmaps, biomes,
 * block entity NBT and the vertical strip bitmask, then regenerate only the
 * section byte array. Sections without virtual blocks are copied verbatim;
 * affected sections are rebuilt from a temporary {@link ChunkSection}.
 */
public final class ChunkPacketMapper {
    private ChunkPacketMapper() {
    }

    public static ChunkDataS2CPacket createFallbackPacket(WorldChunk chunk) {
        return createFallbackPacket(chunk, null);
    }

    public static ChunkDataS2CPacket createFallbackPacket(WorldChunk chunk, ChunkDataS2CPacket realPacket) {
        boolean hasVirtualSections = false;
        for (ChunkSection section : chunk.getSectionArray()) {
            if (!ChunkSection.isEmpty(section) && section.hasAny(VirtualBlockMapping::isVirtual)) {
                hasVirtualSections = true;
                break;
            }
        }

        if (!hasVirtualSections && realPacket != null && !hasVirtualBlockEntityData(realPacket.getBlockEntityTagList())) {
            return realPacket;
        }

        // Real packet: computes heightmaps/biomes/block entities/bitmask the vanilla way.
        ChunkDataS2CPacket packet = new ChunkDataS2CPacket(chunk);

        // Block entities serialized at construction time may embed custom block/item
        // references (moving piston blockState, campfire Items). Remap them as well.
        boolean blockEntitiesChanged = false;
        java.util.List<NbtCompound> blockEntities = packet.getBlockEntityTagList();
        for (int i = 0; i < blockEntities.size(); i++) {
            NbtCompound original = blockEntities.get(i);
            NbtCompound mapped = VirtualNbtMapper.mapBlockEntityNbt(original);
            if (mapped != original) {
                blockEntities.set(i, mapped);
                blockEntitiesChanged = true;
            }
        }

        if (!hasVirtualSections) {
            return !blockEntitiesChanged && realPacket != null ? realPacket : packet;
        }

        PacketByteBuf buffer = new PacketByteBuf(Unpooled.buffer());
        try {
            for (ChunkSection section : chunk.getSectionArray()) {
                if (ChunkSection.isEmpty(section)) {
                    continue;
                }
                if (section.hasAny(VirtualBlockMapping::isVirtual)) {
                    writeMappedSection(buffer, section);
                } else {
                    section.toPacket(buffer);
                }
            }
            byte[] mappedData = buffer.getWrittenBytes();
            ((ChunkDataS2CPacketAccessor) packet).vanillaBackport$setData(mappedData);
            return packet;
        } finally {
            buffer.release();
        }
    }

    private static boolean hasVirtualBlockEntityData(java.util.List<NbtCompound> blockEntities) {
        for (int i = 0; i < blockEntities.size(); i++) {
            NbtCompound original = blockEntities.get(i);
            if (VirtualNbtMapper.mapBlockEntityNbt(original) != original) {
                return true;
            }
        }
        return false;
    }

    private static void writeMappedSection(PacketByteBuf buffer, ChunkSection original) {
        ChunkSection copy = new ChunkSection(original.getYOffset());
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState serverState = original.getBlockState(x, y, z);
                    BlockState clientState = VirtualBlockMapping.getClientBlockState(serverState);
                    if (!clientState.isAir()) {
                        copy.setBlockState(x, y, z, clientState, false);
                    }
                }
            }
        }
        copy.calculateCounts();
        copy.toPacket(buffer);
    }
}
