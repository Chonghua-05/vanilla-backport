package net.vanillabackport.mixin;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.listener.GameEventListener;
import net.minecraft.world.event.listener.SimpleGameEventDispatcher;
import net.vanillabackport.vibration.EuclideanDispatcherExt;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VibrationSystem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Upgrades 1.17.1's {@link SimpleGameEventDispatcher} to 1.20.1's
 * {@code EuclideanGameEventListenerRegistry} behavior:
 * <ul>
 *   <li>Buffers {@code addListener}/{@code removeListener} mutations while
 *       visiting listeners to prevent {@code ConcurrentModificationException};</li>
 *   <li>Checks squared Euclidean distance in {@link Vec3d} space against each
 *       listener's range;</li>
 *   <li>Always resets {@code visiting = false} in {@code finally} without
 *       swallowing listener exceptions (preserving IAE sound suppressors).</li>
 * </ul>
 */
@Mixin(SimpleGameEventDispatcher.class)
public abstract class SimpleGameEventDispatcherMixin implements EuclideanDispatcherExt {
    @Shadow
    @Final
    private List<GameEventListener> listeners;

    @Shadow
    @Final
    private World world;

    @Unique
    private final Set<GameEventListener> vanillaBackport$listenersToRemove = Sets.newHashSet();
    @Unique
    private final List<GameEventListener> vanillaBackport$listenersToAdd = Lists.newArrayList();
    @Unique
    private boolean vanillaBackport$visiting = false;

    @Inject(method = "addListener", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$queueAddWhileVisiting(GameEventListener listener, CallbackInfo ci) {
        if (this.vanillaBackport$visiting) {
            this.vanillaBackport$listenersToAdd.add(listener);
            ci.cancel();
        }
    }

    @Inject(method = "removeListener", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$queueRemoveWhileVisiting(GameEventListener listener, CallbackInfo ci) {
        if (this.vanillaBackport$visiting) {
            this.vanillaBackport$listenersToRemove.add(listener);
            ci.cancel();
        }
    }

    @Override
    public boolean vanillaBackport$visitInRangeListeners(ServerWorld serverWorld, GameEvent event,
                                                         Vec3d pos, GameEventContext context,
                                                         ListenerVisitor visitor) {
        this.vanillaBackport$visiting = true;
        boolean visitedAny = false;
        try {
            Iterator<GameEventListener> iterator = this.listeners.iterator();
            while (iterator.hasNext()) {
                GameEventListener listener = iterator.next();
                if (this.vanillaBackport$listenersToRemove.remove(listener)) {
                    iterator.remove();
                    continue;
                }
                Optional<Vec3d> listenerPosOpt = getPostableListenerPosition(serverWorld, pos, listener);
                if (listenerPosOpt.isPresent()) {
                    visitor.visit(listener, listenerPosOpt.get());
                    visitedAny = true;
                }
            }
        } finally {
            this.vanillaBackport$visiting = false;
            if (!this.vanillaBackport$listenersToAdd.isEmpty()) {
                this.listeners.addAll(this.vanillaBackport$listenersToAdd);
                this.vanillaBackport$listenersToAdd.clear();
            }
            if (!this.vanillaBackport$listenersToRemove.isEmpty()) {
                this.listeners.removeAll(this.vanillaBackport$listenersToRemove);
                this.vanillaBackport$listenersToRemove.clear();
            }
        }
        return visitedAny;
    }

    @Unique
    private static Optional<Vec3d> getPostableListenerPosition(ServerWorld world, Vec3d pos, GameEventListener listener) {
        Optional<Vec3d> listenerPosOpt = VibrationSystem.getPositionVec(listener.getPositionSource(), world);
        if (listenerPosOpt.isEmpty()) {
            return Optional.empty();
        }
        double distSq = listenerPosOpt.get().squaredDistanceTo(pos);
        int range = listener.getRange();
        if (distSq > (double) (range * range)) {
            return Optional.empty();
        }
        return listenerPosOpt;
    }
}
