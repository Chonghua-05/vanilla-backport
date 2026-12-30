package net.vanillabackport.vibration;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtDouble;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.event.GameEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * 1.20-equivalent {@code VibrationInfo} storing a queued/in-flight vibration
 * with exact 1.20.1 NBT serialization schema for forward world compatibility.
 */
public final class VibrationInfo {
    private final GameEvent gameEvent;
    private final float distance;
    private final Vec3d pos;
    @Nullable
    private final UUID uuid;
    @Nullable
    private final UUID projectileOwnerUuid;
    @Nullable
    private final Entity entity;

    public VibrationInfo(GameEvent gameEvent, float distance, Vec3d pos,
                         @Nullable UUID uuid, @Nullable UUID projectileOwnerUuid,
                         @Nullable Entity entity) {
        this.gameEvent = gameEvent;
        this.distance = distance;
        this.pos = pos;
        this.uuid = uuid;
        this.projectileOwnerUuid = projectileOwnerUuid;
        this.entity = entity;
    }

    public VibrationInfo(GameEvent gameEvent, float distance, Vec3d pos,
                         @Nullable UUID uuid, @Nullable UUID projectileOwnerUuid) {
        this(gameEvent, distance, pos, uuid, projectileOwnerUuid, null);
    }

    public VibrationInfo(GameEvent gameEvent, float distance, Vec3d pos, @Nullable Entity entity) {
        this(gameEvent, distance, pos,
                entity == null ? null : entity.getUuid(),
                getProjectileOwnerUuid(entity),
                entity);
    }

    @Nullable
    private static UUID getProjectileOwnerUuid(@Nullable Entity entity) {
        if (entity instanceof ProjectileEntity) {
            Entity owner = ((ProjectileEntity) entity).getOwner();
            if (owner != null) {
                return owner.getUuid();
            }
        }
        return null;
    }

    public GameEvent gameEvent() {
        return this.gameEvent;
    }

    public float distance() {
        return this.distance;
    }

    public Vec3d pos() {
        return this.pos;
    }

    @Nullable
    public UUID uuid() {
        return this.uuid;
    }

    @Nullable
    public UUID projectileOwnerUuid() {
        return this.projectileOwnerUuid;
    }

    public Optional<Entity> getEntity(ServerWorld world) {
        if (this.entity != null) {
            return Optional.of(this.entity);
        }
        if (this.uuid != null) {
            return Optional.ofNullable(world.getEntity(this.uuid));
        }
        return Optional.empty();
    }

    public Optional<Entity> getProjectileOwner(ServerWorld world) {
        Optional<Entity> directOwner = this.getEntity(world)
                .filter(e -> e instanceof ProjectileEntity)
                .map(e -> (ProjectileEntity) e)
                .map(ProjectileEntity::getOwner);
        if (directOwner.isPresent()) {
            return directOwner;
        }
        if (this.projectileOwnerUuid != null) {
            return Optional.ofNullable(world.getEntity(this.projectileOwnerUuid));
        }
        return Optional.empty();
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        Identifier id = Registry.GAME_EVENT.getId(this.gameEvent);
        if (id != null) {
            nbt.putString("game_event", id.toString());
        }
        nbt.putFloat("distance", this.distance);
        NbtList posList = new NbtList();
        posList.add(NbtDouble.of(this.pos.x));
        posList.add(NbtDouble.of(this.pos.y));
        posList.add(NbtDouble.of(this.pos.z));
        nbt.put("pos", posList);
        if (this.uuid != null) {
            nbt.putUuid("source", this.uuid);
        }
        if (this.projectileOwnerUuid != null) {
            nbt.putUuid("projectile_owner", this.projectileOwnerUuid);
        }
        return nbt;
    }

    @Nullable
    public static VibrationInfo fromNbt(NbtCompound nbt) {
        if (nbt == null || !nbt.contains("game_event", NbtElement.STRING_TYPE)) {
            return null;
        }
        Identifier id = Identifier.tryParse(nbt.getString("game_event"));
        if (id == null || !Registry.GAME_EVENT.containsId(id)) {
            return null;
        }
        GameEvent event = Registry.GAME_EVENT.get(id);
        float distance = nbt.getFloat("distance");
        NbtList posList = nbt.getList("pos", NbtElement.DOUBLE_TYPE);
        if (posList.size() < 3) {
            return null;
        }
        Vec3d pos = new Vec3d(posList.getDouble(0), posList.getDouble(1), posList.getDouble(2));
        UUID uuid = nbt.containsUuid("source") ? nbt.getUuid("source") : null;
        UUID ownerUuid = nbt.containsUuid("projectile_owner") ? nbt.getUuid("projectile_owner") : null;
        return new VibrationInfo(event, distance, pos, uuid, ownerUuid);
    }
}
