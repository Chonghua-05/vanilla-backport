package net.vanillabackport.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * 1.20-equivalent {@code GameEvent.Context} carrying the emitting entity and
 * affected block state (used for {@code #minecraft:dampens_vibrations} checks).
 */
public final class GameEventContext {
    public static final GameEventContext EMPTY = new GameEventContext(null, null);

    @Nullable
    private final Entity sourceEntity;
    @Nullable
    private final BlockState affectedState;

    private GameEventContext(@Nullable Entity sourceEntity, @Nullable BlockState affectedState) {
        this.sourceEntity = sourceEntity;
        this.affectedState = affectedState;
    }

    public static GameEventContext of(@Nullable Entity sourceEntity) {
        return sourceEntity == null ? EMPTY : new GameEventContext(sourceEntity, null);
    }

    public static GameEventContext of(@Nullable BlockState affectedState) {
        return affectedState == null ? EMPTY : new GameEventContext(null, affectedState);
    }

    public static GameEventContext of(@Nullable Entity sourceEntity, @Nullable BlockState affectedState) {
        if (sourceEntity == null && affectedState == null) {
            return EMPTY;
        }
        return new GameEventContext(sourceEntity, affectedState);
    }

    @Nullable
    public Entity sourceEntity() {
        return this.sourceEntity;
    }

    @Nullable
    public BlockState affectedState() {
        return this.affectedState;
    }
}
