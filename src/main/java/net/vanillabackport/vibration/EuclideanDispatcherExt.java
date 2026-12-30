package net.vanillabackport.vibration;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.listener.GameEventListener;

/**
 * Duck interface on {@code SimpleGameEventDispatcher} providing 1.20.1's
 * re-entrant-safe {@code EuclideanGameEventListenerRegistry} visitation.
 */
public interface EuclideanDispatcherExt {
    @FunctionalInterface
    interface ListenerVisitor {
        void visit(GameEventListener listener, Vec3d listenerPos);
    }

    boolean vanillaBackport$visitInRangeListeners(
            ServerWorld world,
            GameEvent event,
            Vec3d pos,
            GameEventContext context,
            ListenerVisitor visitor
    );
}
