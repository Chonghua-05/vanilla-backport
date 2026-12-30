package net.vanillabackport.vibration;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.GameEventTags;
import net.minecraft.tag.Tag;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockStateRaycastContext;
import net.minecraft.world.Vibration;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Full 1.20.1 {@code VibrationSystem} backport (Data, User, Listener, Ticker,
 * 1-15 frequency table, resonance lookup, and 6-ray wool occlusion).
 *
 * <p>Preserves exact 1.20.1 synchronous evaluation order inside
 * {@link Listener#handleGameEvent} with zero exception swallowing so vanilla
 * 1.20 technical mechanics (including IAE sound suppressors) behave identically.
 */
public interface VibrationSystem {
    /**
     * Exact 1.20.1 vibration frequency map (1..15, default 0).
     * Maps both 1.17.1 vanilla {@link GameEvent} constants (preserving renamed
     * equivalents like {@code BLOCK_PRESS}/{@code BLOCK_SWITCH}/{@code PISTON_EXTEND})
     * and backported 1.20 events ({@code NOTE_BLOCK_PLAY}, {@code TELEPORT},
     * {@code ITEM_INTERACT_FINISH}, {@code ENTITY_MOUNT}/{@code DISMOUNT},
     * {@code RESONATE_1..15}).
     */
    Object2IntMap<GameEvent> FREQUENCIES = Object2IntMaps.unmodifiable(
            Util.make(new Object2IntOpenHashMap<>(), map -> {
                map.defaultReturnValue(0);

                // Frequency 1
                map.put(GameEvent.STEP, 1);
                map.put(GameEvent.SWIM, 1);
                map.put(GameEvent.FLAP, 1);

                // Frequency 2
                map.put(GameEvent.PROJECTILE_LAND, 2);
                map.put(GameEvent.HIT_GROUND, 2);
                map.put(GameEvent.SPLASH, 2);

                // Frequency 3
                map.put(VanillaBackportGameEvents.ITEM_INTERACT_FINISH, 3);
                map.put(GameEvent.FISHING_ROD_REEL_IN, 3);
                map.put(GameEvent.PROJECTILE_SHOOT, 3);
                map.put(VanillaBackportGameEvents.INSTRUMENT_PLAY, 3);

                // Frequency 4
                map.put(GameEvent.RAVAGER_ROAR, 4);
                map.put(GameEvent.WOLF_SHAKING, 4);
                map.put(GameEvent.ELYTRA_FREE_FALL, 4);

                // Frequency 5
                map.put(VanillaBackportGameEvents.ENTITY_DISMOUNT, 5);
                map.put(GameEvent.EQUIP, 5);

                // Frequency 6
                map.put(GameEvent.MOB_INTERACT, 6);
                map.put(GameEvent.SHEAR, 6);
                map.put(VanillaBackportGameEvents.ENTITY_MOUNT, 6);

                // Frequency 7
                map.put(GameEvent.ENTITY_DAMAGED, 7);

                // Frequency 8
                map.put(GameEvent.DRINKING_FINISH, 8);
                map.put(GameEvent.EAT, 8);

                // Frequency 9
                map.put(GameEvent.CONTAINER_CLOSE, 9);
                map.put(GameEvent.SHULKER_CLOSE, 9);
                map.put(GameEvent.BLOCK_CLOSE, 9);
                map.put(GameEvent.BLOCK_UNSWITCH, 9);
                map.put(GameEvent.BLOCK_UNPRESS, 9);
                map.put(GameEvent.PISTON_CONTRACT, 9);
                map.put(GameEvent.BLOCK_DETACH, 9);

                // Frequency 10
                map.put(GameEvent.CONTAINER_OPEN, 10);
                map.put(GameEvent.SHULKER_OPEN, 10);
                map.put(GameEvent.BLOCK_OPEN, 10);
                map.put(GameEvent.BLOCK_SWITCH, 10);
                map.put(GameEvent.BLOCK_PRESS, 10);
                map.put(GameEvent.PISTON_EXTEND, 10);
                map.put(GameEvent.DISPENSE_FAIL, 10);
                map.put(GameEvent.BLOCK_ATTACH, 10);
                map.put(GameEvent.PRIME_FUSE, 10);
                map.put(VanillaBackportGameEvents.NOTE_BLOCK_PLAY, 10);

                // Frequency 11
                map.put(GameEvent.BLOCK_CHANGE, 11);
                map.put(GameEvent.RING_BELL, 11);

                // Frequency 12
                map.put(GameEvent.BLOCK_DESTROY, 12);
                map.put(GameEvent.FLUID_PICKUP, 12);

                // Frequency 13
                map.put(GameEvent.BLOCK_PLACE, 13);
                map.put(GameEvent.FLUID_PLACE, 13);

                // Frequency 14
                map.put(GameEvent.ENTITY_PLACE, 14);
                map.put(GameEvent.LIGHTNING_STRIKE, 14);
                map.put(VanillaBackportGameEvents.TELEPORT, 14);

                // Frequency 15
                map.put(GameEvent.ENTITY_KILLED, 15);
                map.put(GameEvent.EXPLODE, 15);

                // Amethyst resonance frequencies 1..15
                for (int freq = 1; freq <= 15; freq++) {
                    map.put(getResonanceEventByFrequency(freq), freq);
                }
            })
    );

    Data getVibrationData();

    User getVibrationUser();

    static int getGameEventFrequency(GameEvent event) {
        return FREQUENCIES.getInt(event);
    }

    static GameEvent getResonanceEventByFrequency(int frequency) {
        return VanillaBackportGameEvents.RESONANCE_EVENTS[frequency - 1];
    }

    static int getRedstoneStrengthForDistance(float distance, int range) {
        double scale = 15.0 / (double) range;
        return Math.max(1, 15 - MathHelper.floor(scale * (double) distance));
    }

    static Optional<Vec3d> getPositionVec(PositionSource source, World world) {
        return source.getPos(world).map(Vec3d::ofCenter);
    }

    final class Data {
        public static final String NBT_KEY = "listener";

        @Nullable
        VibrationInfo currentVibration;
        private int travelTimeInTicks;
        final VibrationSelector selectionStrategy;
        private boolean reloadVibrationParticle;

        private Data(@Nullable VibrationInfo currentVibration, VibrationSelector selectionStrategy,
                     int travelTimeInTicks, boolean reloadVibrationParticle) {
            this.currentVibration = currentVibration;
            this.travelTimeInTicks = travelTimeInTicks;
            this.selectionStrategy = selectionStrategy;
            this.reloadVibrationParticle = reloadVibrationParticle;
        }

        public Data() {
            this(null, new VibrationSelector(), 0, false);
        }

        public VibrationSelector getSelectionStrategy() {
            return this.selectionStrategy;
        }

        @Nullable
        public VibrationInfo getCurrentVibration() {
            return this.currentVibration;
        }

        public void setCurrentVibration(@Nullable VibrationInfo currentVibration) {
            this.currentVibration = currentVibration;
        }

        public int getTravelTimeInTicks() {
            return this.travelTimeInTicks;
        }

        public void setTravelTimeInTicks(int travelTimeInTicks) {
            this.travelTimeInTicks = travelTimeInTicks;
        }

        public void decrementTravelTime() {
            this.travelTimeInTicks = Math.max(0, this.travelTimeInTicks - 1);
        }

        public boolean shouldReloadVibrationParticle() {
            return this.reloadVibrationParticle;
        }

        public void setReloadVibrationParticle(boolean reload) {
            this.reloadVibrationParticle = reload;
        }

        public NbtCompound writeNbt() {
            NbtCompound nbt = new NbtCompound();
            if (this.currentVibration != null) {
                nbt.put("event", this.currentVibration.writeNbt());
            }
            nbt.put("selector", this.selectionStrategy.writeNbt());
            nbt.putInt("event_delay", this.travelTimeInTicks);
            return nbt;
        }

        public static Data fromNbt(NbtCompound nbt) {
            if (nbt == null) {
                return new Data();
            }
            VibrationInfo event = nbt.contains("event", NbtElement.COMPOUND_TYPE)
                    ? VibrationInfo.fromNbt(nbt.getCompound("event"))
                    : null;
            VibrationSelector selector = nbt.contains("selector", NbtElement.COMPOUND_TYPE)
                    ? VibrationSelector.fromNbt(nbt.getCompound("selector"))
                    : new VibrationSelector();
            int delay = Math.max(0, nbt.getInt("event_delay"));
            return new Data(event, selector, delay, true);
        }
    }

    interface User {
        int getRange();

        PositionSource getPositionSource();

        boolean canAcceptVibration(ServerWorld world, BlockPos pos, GameEvent event, GameEventContext context);

        void accept(ServerWorld world, BlockPos pos, GameEvent event,
                    @Nullable Entity sourceEntity, @Nullable Entity projectileOwner, float distance);

        default Tag<GameEvent> getTag() {
            return GameEventTags.VIBRATIONS;
        }

        default boolean triggersAvoidVibration() {
            return false;
        }

        default boolean requiresAdjacentChunksTicking() {
            return false;
        }

        default int calculateDelay(float distance) {
            return MathHelper.floor(distance);
        }

        default boolean isValidVibration(GameEvent event, GameEventContext context) {
            if (!this.getTag().contains(event)) {
                return false;
            }
            Entity sourceEntity = context.sourceEntity();
            if (sourceEntity != null) {
                if (sourceEntity.isSpectator()) {
                    return false;
                }
                if (sourceEntity.bypassesSteppingEffects() && GameEventTags.IGNORE_VIBRATIONS_SNEAKING.contains(event)) {
                    return false;
                }
                if (sourceEntity.occludeVibrationSignals()) {
                    return false;
                }
            }
            if (context.affectedState() != null) {
                return !VanillaBackportTags.isDampeningBlock(context.affectedState());
            }
            return true;
        }

        default void onDataChanged() {
        }
    }

    final class Listener implements ContextAwareGameEventListener {
        private final VibrationSystem system;

        public Listener(VibrationSystem system) {
            this.system = system;
        }

        @Override
        public PositionSource getPositionSource() {
            return this.system.getVibrationUser().getPositionSource();
        }

        @Override
        public int getRange() {
            return this.system.getVibrationUser().getRange();
        }

        @Override
        public boolean listen(World world, GameEvent event, @Nullable Entity entity, BlockPos pos) {
            if (world instanceof ServerWorld) {
                return this.handleGameEvent((ServerWorld) world, event, GameEventContext.of(entity), Vec3d.ofCenter(pos));
            }
            return false;
        }

        @Override
        public boolean handleGameEvent(ServerWorld world, GameEvent event, GameEventContext context, Vec3d pos) {
            Data data = this.system.getVibrationData();
            User user = this.system.getVibrationUser();
            if (data.getCurrentVibration() != null) {
                return false;
            }
            if (!user.isValidVibration(event, context)) {
                return false;
            }
            Optional<Vec3d> targetOpt = getPositionVec(user.getPositionSource(), world);
            if (targetOpt.isEmpty()) {
                return false;
            }
            Vec3d targetPos = targetOpt.get();
            // Intentionally unguarded: mirrors 1.20.1 exactly so block-state property
            // checks (including IAE sound suppressors) propagate synchronously.
            if (!user.canAcceptVibration(world, new BlockPos(pos), event, context)) {
                return false;
            }
            if (isOccluded(world, pos, targetPos)) {
                return false;
            }
            this.scheduleVibration(world, data, event, context, pos, targetPos);
            return true;
        }

        public void forceScheduleVibration(ServerWorld world, GameEvent event, GameEventContext context, Vec3d pos) {
            getPositionVec(this.system.getVibrationUser().getPositionSource(), world).ifPresent(
                    targetPos -> this.scheduleVibration(world, this.system.getVibrationData(), event, context, pos, targetPos)
            );
        }

        private void scheduleVibration(ServerWorld world, Data data, GameEvent event,
                                       GameEventContext context, Vec3d sourcePos, Vec3d targetPos) {
            data.selectionStrategy.addCandidate(
                    new VibrationInfo(event, (float) sourcePos.distanceTo(targetPos), sourcePos, context.sourceEntity()),
                    world.getTime()
            );
        }

        public static float distanceBetweenInBlocks(BlockPos a, BlockPos b) {
            return (float) Math.sqrt(a.getSquaredDistance(b));
        }

        /**
         * Exact 1.20.1 6-ray wool occlusion test.
         * Centers both endpoints to block centers and nudges the origin by
         * {@code 1.0E-5F} along each of the 6 cardinal directions; occluded
         * only when all 6 rays strike a block in {@link BlockTags#OCCLUDES_VIBRATION_SIGNALS}.
         */
        public static boolean isOccluded(World world, Vec3d start, Vec3d end) {
            Vec3d from = new Vec3d(
                    (double) MathHelper.floor(start.x) + 0.5,
                    (double) MathHelper.floor(start.y) + 0.5,
                    (double) MathHelper.floor(start.z) + 0.5
            );
            Vec3d to = new Vec3d(
                    (double) MathHelper.floor(end.x) + 0.5,
                    (double) MathHelper.floor(end.y) + 0.5,
                    (double) MathHelper.floor(end.z) + 0.5
            );
            double nudge = 1.0E-5F;
            for (Direction dir : Direction.values()) {
                Vec3d nudged = from.add(
                        (double) dir.getOffsetX() * nudge,
                        (double) dir.getOffsetY() * nudge,
                        (double) dir.getOffsetZ() * nudge
                );
                if (world.raycast(new BlockStateRaycastContext(
                        nudged,
                        to,
                        state -> state.isIn(BlockTags.OCCLUDES_VIBRATION_SIGNALS)
                )).getType() != HitResult.Type.BLOCK) {
                    return false;
                }
            }
            return true;
        }
    }

    final class Ticker {
        private Ticker() {
        }

        public static void tick(World world, Data data, User user) {
            if (!(world instanceof ServerWorld)) {
                return;
            }
            ServerWorld serverWorld = (ServerWorld) world;
            if (data.currentVibration == null) {
                trySelectAndScheduleVibration(serverWorld, data, user);
            }
            if (data.currentVibration == null) {
                return;
            }
            boolean dirty = data.getTravelTimeInTicks() > 0;
            tryReloadVibrationParticle(serverWorld, data, user);
            data.decrementTravelTime();
            if (data.getTravelTimeInTicks() <= 0) {
                dirty = receiveVibration(serverWorld, data, user, data.currentVibration);
            }
            if (dirty) {
                user.onDataChanged();
            }
        }

        private static void trySelectAndScheduleVibration(ServerWorld world, Data data, User user) {
            data.getSelectionStrategy().chooseCandidate(world.getTime()).ifPresent(info -> {
                data.setCurrentVibration(info);
                Vec3d origin = info.pos();
                data.setTravelTimeInTicks(user.calculateDelay(info.distance()));
                world.sendVibrationPacket(new Vibration(
                        new BlockPos(origin),
                        user.getPositionSource(),
                        data.getTravelTimeInTicks()
                ));
                user.onDataChanged();
                data.getSelectionStrategy().clear();
            });
        }

        private static void tryReloadVibrationParticle(ServerWorld world, Data data, User user) {
            if (!data.shouldReloadVibrationParticle()) {
                return;
            }
            if (data.currentVibration == null) {
                data.setReloadVibrationParticle(false);
                return;
            }
            Vec3d origin = data.currentVibration.pos();
            PositionSource positionSource = user.getPositionSource();
            Vec3d target = getPositionVec(positionSource, world).orElse(origin);
            int remaining = data.getTravelTimeInTicks();
            int total = user.calculateDelay(data.currentVibration.distance());
            double progress = total > 0 ? 1.0 - (double) remaining / (double) total : 1.0;
            double x = MathHelper.lerp(progress, origin.x, target.x);
            double y = MathHelper.lerp(progress, origin.y, target.y);
            double z = MathHelper.lerp(progress, origin.z, target.z);
            world.sendVibrationPacket(new Vibration(
                    new BlockPos(x, y, z),
                    positionSource,
                    remaining
            ));
            data.setReloadVibrationParticle(false);
        }

        private static boolean receiveVibration(ServerWorld world, Data data, User user, VibrationInfo info) {
            BlockPos sourcePos = new BlockPos(info.pos());
            BlockPos targetPos = user.getPositionSource().getPos(world).orElse(sourcePos);
            if (user.requiresAdjacentChunksTicking() && !areAdjacentChunksTicking(world, targetPos)) {
                return false;
            }
            user.accept(
                    world,
                    sourcePos,
                    info.gameEvent(),
                    info.getEntity(world).orElse(null),
                    info.getProjectileOwner(world).orElse(null),
                    Listener.distanceBetweenInBlocks(sourcePos, targetPos)
            );
            data.setCurrentVibration(null);
            return true;
        }

        private static boolean areAdjacentChunksTicking(ServerWorld world, BlockPos pos) {
            ChunkPos center = new ChunkPos(pos);
            for (int cx = center.x - 1; cx <= center.x + 1; cx++) {
                for (int cz = center.z - 1; cz <= center.z + 1; cz++) {
                    WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                    if (chunk == null || !world.getChunkManager().isTickingFutureReady(chunk.getPos().toLong())) {
                        return false;
                    }
                }
            }
            return true;
        }
    }
}
