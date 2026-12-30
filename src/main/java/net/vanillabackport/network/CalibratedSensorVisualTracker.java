package net.vanillabackport.network;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.EntitiesDestroyS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityTrackerUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.MobSpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.EulerAngle;
import net.minecraft.world.chunk.WorldChunk;
import net.vanillabackport.block.CalibratedSculkSensorBlock;
import net.vanillabackport.block.VanillaBackportBlocks;
import net.vanillabackport.block.entity.CalibratedSculkSensorBlockEntity;
import net.vanillabackport.mixin.EntityAccessor;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Packet-only visual indicator for {@code minecraft:calibrated_sculk_sensor} on
 * non-mod / ViaVersion clients.
 *
 * <p>Spawns a lightweight invisible small marker {@link ArmorStandEntity}
 * packet (never registered in {@link ServerWorld} or saved to disk) wearing an
 * {@link Items#AMETHYST_CLUSTER} shifted and tilted slightly toward the
 * calibration input side ({@code FACING.getOpposite()}). Every packet uses 100%
 * vanilla 1.17.1 entity metadata for full ViaVersion compatibility, and markers
 * are tracked per chunk so chunk unwatch, chunk unload, block break, and block
 * rotation clean up with zero leaks.
 */
public final class CalibratedSensorVisualTracker {
    private static final Map<ServerWorld, Map<Long, Map<BlockPos, MarkerEntry>>> WORLD_MARKERS = new WeakHashMap<>();
    private static final List<Pair<EquipmentSlot, ItemStack>> AMETHYST_HEAD_EQUIPMENT =
            Collections.singletonList(Pair.of(EquipmentSlot.HEAD, new ItemStack(Items.AMETHYST_CLUSTER)));
    private static final byte MARKER_FLAGS = (byte) (
            ArmorStandEntity.SMALL_FLAG | ArmorStandEntity.HIDE_BASE_PLATE_FLAG | ArmorStandEntity.MARKER_FLAG
    );
    private static final EulerAngle CRYSTAL_HEAD_TILT = new EulerAngle(22.0F, 0.0F, 0.0F);

    private CalibratedSensorVisualTracker() {
    }

    public static void onChunkSent(ServerPlayerEntity player, WorldChunk chunk) {
        if (VanillaBackportHandshake.hasClientMod(player.networkHandler.getConnection())) {
            return;
        }
        if (!(chunk.getWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) chunk.getWorld();
        Map<BlockPos, MarkerEntry> chunkMarkers = null;

        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (!(be instanceof CalibratedSculkSensorBlockEntity)) {
                continue;
            }
            BlockPos pos = be.getPos();
            BlockState state = chunk.getBlockState(pos);
            if (!state.isOf(VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR)) {
                continue;
            }
            Direction facing = state.get(CalibratedSculkSensorBlock.FACING);
            if (chunkMarkers == null) {
                chunkMarkers = getOrCreateChunkMap(world, chunk.getPos().toLong());
            }
            BlockPos immutablePos = pos.toImmutable();
            MarkerEntry entry = chunkMarkers.get(immutablePos);
            if (entry == null || entry.facing != facing) {
                entry = createMarkerEntry(facing);
                chunkMarkers.put(immutablePos, entry);
            }
            sendSpawnPackets(player, world, immutablePos, entry);
        }
    }

    public static void onChunkUnwatched(ServerPlayerEntity player, ChunkPos chunkPos) {
        if (VanillaBackportHandshake.hasClientMod(player.networkHandler.getConnection())) {
            return;
        }
        ServerWorld world = player.getServerWorld();
        Map<Long, Map<BlockPos, MarkerEntry>> worldMap = WORLD_MARKERS.get(world);
        if (worldMap == null) {
            return;
        }
        Map<BlockPos, MarkerEntry> chunkMarkers = worldMap.get(chunkPos.toLong());
        if (chunkMarkers == null || chunkMarkers.isEmpty()) {
            return;
        }
        IntList ids = new IntArrayList(chunkMarkers.size());
        for (MarkerEntry entry : chunkMarkers.values()) {
            ids.add(entry.entityId);
        }
        player.networkHandler.sendPacket(new EntitiesDestroyS2CPacket(ids));
    }

    public static void onBlockAddedOrRotated(ServerWorld world, BlockPos pos, BlockState state) {
        if (!state.isOf(VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR)) {
            return;
        }
        ChunkPos chunkPos = new ChunkPos(pos);
        Map<BlockPos, MarkerEntry> chunkMarkers = getOrCreateChunkMap(world, chunkPos.toLong());
        BlockPos immutablePos = pos.toImmutable();
        MarkerEntry previous = chunkMarkers.get(immutablePos);
        Direction facing = state.get(CalibratedSculkSensorBlock.FACING);
        if (previous != null && previous.facing == facing) {
            return;
        }
        MarkerEntry next = createMarkerEntry(facing);
        chunkMarkers.put(immutablePos, next);

        EntitiesDestroyS2CPacket destroyPacket = previous != null ? new EntitiesDestroyS2CPacket(previous.entityId) : null;
        MarkerPackets spawnPackets = buildSpawnPackets(world, immutablePos, next);
        world.getChunkManager().threadedAnvilChunkStorage.getPlayersWatchingChunk(chunkPos, false)
                .forEach(player -> {
                    if (!VanillaBackportHandshake.hasClientMod(player.networkHandler.getConnection())) {
                        if (destroyPacket != null) {
                            player.networkHandler.sendPacket(destroyPacket);
                        }
                        spawnPackets.sendTo(player);
                    }
                });
    }

    public static void onBlockRemoved(ServerWorld world, BlockPos pos) {
        Map<Long, Map<BlockPos, MarkerEntry>> worldMap = WORLD_MARKERS.get(world);
        if (worldMap == null) {
            return;
        }
        ChunkPos chunkPos = new ChunkPos(pos);
        long key = chunkPos.toLong();
        Map<BlockPos, MarkerEntry> chunkMarkers = worldMap.get(key);
        if (chunkMarkers == null) {
            return;
        }
        MarkerEntry removed = chunkMarkers.remove(pos);
        if (chunkMarkers.isEmpty()) {
            worldMap.remove(key);
        }
        if (removed == null) {
            return;
        }
        EntitiesDestroyS2CPacket destroyPacket = new EntitiesDestroyS2CPacket(removed.entityId);
        world.getChunkManager().threadedAnvilChunkStorage.getPlayersWatchingChunk(chunkPos, false)
                .forEach(player -> {
                    if (!VanillaBackportHandshake.hasClientMod(player.networkHandler.getConnection())) {
                        player.networkHandler.sendPacket(destroyPacket);
                    }
                });
    }

    public static void onChunkUnloaded(ServerWorld world, WorldChunk chunk) {
        Map<Long, Map<BlockPos, MarkerEntry>> worldMap = WORLD_MARKERS.get(world);
        if (worldMap != null) {
            worldMap.remove(chunk.getPos().toLong());
        }
    }

    private static Map<BlockPos, MarkerEntry> getOrCreateChunkMap(ServerWorld world, long chunkKey) {
        return WORLD_MARKERS
                .computeIfAbsent(world, w -> new HashMap<>())
                .computeIfAbsent(chunkKey, k -> new HashMap<>());
    }

    private static MarkerEntry createMarkerEntry(Direction facing) {
        int entityId = EntityAccessor.vanillaBackport$getCurrentId().incrementAndGet();
        return new MarkerEntry(entityId, UUID.randomUUID(), facing);
    }

    private static void sendSpawnPackets(ServerPlayerEntity player, ServerWorld world,
                                         BlockPos pos, MarkerEntry entry) {
        buildSpawnPackets(world, pos, entry).sendTo(player);
    }

    private static MarkerPackets buildSpawnPackets(ServerWorld world, BlockPos pos, MarkerEntry entry) {
        Direction inputDir = entry.facing.getOpposite();
        double x = (double) pos.getX() + 0.5 + (double) inputDir.getOffsetX() * 0.18;
        double y = (double) pos.getY() - 0.14;
        double z = (double) pos.getZ() + 0.5 + (double) inputDir.getOffsetZ() * 0.18;
        float yaw = inputDir.asRotation();

        ArmorStandEntity dummy = new ArmorStandEntity(world, x, y, z);
        dummy.setId(entry.entityId);
        dummy.setUuid(entry.uuid);
        dummy.setYaw(yaw);
        dummy.setBodyYaw(yaw);
        dummy.setHeadYaw(yaw);
        dummy.setInvisible(true);
        dummy.setNoGravity(true);
        dummy.getDataTracker().set(ArmorStandEntity.ARMOR_STAND_FLAGS, MARKER_FLAGS);
        dummy.setHeadRotation(CRYSTAL_HEAD_TILT);

        return new MarkerPackets(
                new MobSpawnS2CPacket(dummy),
                new EntityTrackerUpdateS2CPacket(entry.entityId, dummy.getDataTracker(), true),
                new EntityEquipmentUpdateS2CPacket(entry.entityId, AMETHYST_HEAD_EQUIPMENT)
        );
    }

    private static final class MarkerEntry {
        final int entityId;
        final UUID uuid;
        final Direction facing;

        MarkerEntry(int entityId, UUID uuid, Direction facing) {
            this.entityId = entityId;
            this.uuid = uuid;
            this.facing = facing;
        }
    }

    private static final class MarkerPackets {
        final MobSpawnS2CPacket spawn;
        final EntityTrackerUpdateS2CPacket metadata;
        final EntityEquipmentUpdateS2CPacket equipment;

        MarkerPackets(MobSpawnS2CPacket spawn, EntityTrackerUpdateS2CPacket metadata,
                      EntityEquipmentUpdateS2CPacket equipment) {
            this.spawn = spawn;
            this.metadata = metadata;
            this.equipment = equipment;
        }

        void sendTo(ServerPlayerEntity player) {
            player.networkHandler.sendPacket(this.spawn);
            player.networkHandler.sendPacket(this.metadata);
            player.networkHandler.sendPacket(this.equipment);
        }
    }
}
