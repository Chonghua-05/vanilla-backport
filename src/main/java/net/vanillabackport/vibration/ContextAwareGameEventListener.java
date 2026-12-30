package net.vanillabackport.vibration;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.listener.GameEventListener;

/**
 * Extension of 1.17.1's {@link GameEventListener} supporting 1.20.1's
 * {@link GameEventContext}, precise {@link Vec3d} origin coordinates, and
 * {@link DeliveryMode}.
 */
public interface ContextAwareGameEventListener extends GameEventListener {
    enum DeliveryMode {
        UNSPECIFIED,
        BY_DISTANCE
    }

    boolean handleGameEvent(ServerWorld world, GameEvent event, GameEventContext context, Vec3d pos);

    default DeliveryMode getDeliveryMode() {
        return DeliveryMode.UNSPECIFIED;
    }
}
