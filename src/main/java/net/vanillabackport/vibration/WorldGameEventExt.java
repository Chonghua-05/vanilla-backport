package net.vanillabackport.vibration;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

/**
 * Duck interface on {@link net.minecraft.world.World} for emitting 1.20-style
 * context-aware {@link GameEvent}s with {@link Vec3d} or {@link BlockPos} origins.
 */
public interface WorldGameEventExt {
    void vanillaBackport$emitGameEvent(GameEvent event, Vec3d pos, GameEventContext context);

    default void vanillaBackport$emitGameEvent(GameEvent event, BlockPos pos, GameEventContext context) {
        this.vanillaBackport$emitGameEvent(event, Vec3d.ofCenter(pos), context);
    }
}
