package net.vanillabackport.mixin;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.WorldChunk;
import net.vanillabackport.network.CalibratedSensorVisualTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Releases cached packet-only visual marker entries when a chunk unloads from
 * {@link ServerWorld}.
 */
@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {
    @Inject(method = "unloadEntities", at = @At("TAIL"))
    private void vanillaBackport$cleanupChunkMarkers(WorldChunk chunk, CallbackInfo ci) {
        CalibratedSensorVisualTracker.onChunkUnloaded((ServerWorld) (Object) this, chunk);
    }
}
