package net.vanillabackport.vibration;

import net.minecraft.server.network.DebugInfoSender;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.listener.GameEventDispatcher;
import net.minecraft.world.event.listener.GameEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Exact 1.20.1 {@code GameEventDispatcher} logic:
 * visits chunk sections within {@code range}, delivers {@code UNSPECIFIED}
 * listeners synchronously in section order, collects {@code BY_DISTANCE}
 * listeners into a queue sorted ascending by squared distance, and never
 * swallows exceptions thrown by listeners (preserving IAE sound suppressors).
 */
public final class GameEventDispatchHelper {
    private GameEventDispatchHelper() {
    }

    public static void dispatch(ServerWorld world, GameEvent event, Vec3d pos, GameEventContext context, int range) {
        BlockPos blockPos = new BlockPos(pos);
        int minSectionX = ChunkSectionPos.getSectionCoord(blockPos.getX() - range);
        int minSectionY = ChunkSectionPos.getSectionCoord(blockPos.getY() - range);
        int minSectionZ = ChunkSectionPos.getSectionCoord(blockPos.getZ() - range);
        int maxSectionX = ChunkSectionPos.getSectionCoord(blockPos.getX() + range);
        int maxSectionY = ChunkSectionPos.getSectionCoord(blockPos.getY() + range);
        int maxSectionZ = ChunkSectionPos.getSectionCoord(blockPos.getZ() + range);

        List<ListenerInfo> delayedByDistance = new ArrayList<>();
        EuclideanDispatcherExt.ListenerVisitor visitor = (listener, listenerPos) -> {
            if (listener instanceof ContextAwareGameEventListener) {
                ContextAwareGameEventListener ctxListener = (ContextAwareGameEventListener) listener;
                if (ctxListener.getDeliveryMode() == ContextAwareGameEventListener.DeliveryMode.BY_DISTANCE) {
                    delayedByDistance.add(new ListenerInfo(event, pos, context, listener, listenerPos));
                } else {
                    ctxListener.handleGameEvent(world, event, context, pos);
                }
            } else {
                listener.listen(world, event, context.sourceEntity(), blockPos);
            }
        };

        boolean anyVisited = false;
        for (int cx = minSectionX; cx <= maxSectionX; cx++) {
            for (int cz = minSectionZ; cz <= maxSectionZ; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int cy = minSectionY; cy <= maxSectionY; cy++) {
                    GameEventDispatcher dispatcher = chunk.getGameEventDispatcher(cy);
                    if (dispatcher instanceof EuclideanDispatcherExt) {
                        anyVisited |= ((EuclideanDispatcherExt) dispatcher)
                                .vanillaBackport$visitInRangeListeners(world, event, pos, context, visitor);
                    } else if (dispatcher != GameEventDispatcher.EMPTY) {
                        dispatcher.dispatch(event, context.sourceEntity(), blockPos);
                    }
                }
            }
        }

        if (!delayedByDistance.isEmpty()) {
            handleQueuedByDistance(world, delayedByDistance);
        }

        if (anyVisited) {
            DebugInfoSender.sendGameEvent(world, event, blockPos);
        }
    }

    private static void handleQueuedByDistance(ServerWorld world, List<ListenerInfo> queued) {
        Collections.sort(queued);
        for (ListenerInfo info : queued) {
            if (info.recipient instanceof ContextAwareGameEventListener) {
                ((ContextAwareGameEventListener) info.recipient)
                        .handleGameEvent(world, info.gameEvent, info.context, info.source);
            } else {
                info.recipient.listen(world, info.gameEvent, info.context.sourceEntity(), new BlockPos(info.source));
            }
        }
    }

    private static final class ListenerInfo implements Comparable<ListenerInfo> {
        final GameEvent gameEvent;
        final Vec3d source;
        final GameEventContext context;
        final GameEventListener recipient;
        final double distanceToRecipient;

        ListenerInfo(GameEvent gameEvent, Vec3d source, GameEventContext context,
                     GameEventListener recipient, Vec3d recipientPos) {
            this.gameEvent = gameEvent;
            this.source = source;
            this.context = context;
            this.recipient = recipient;
            this.distanceToRecipient = source.squaredDistanceTo(recipientPos);
        }

        @Override
        public int compareTo(ListenerInfo other) {
            return Double.compare(this.distanceToRecipient, other.distanceToRecipient);
        }
    }
}
