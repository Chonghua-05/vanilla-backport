package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityVibrationMixin {
    @Inject(method = "tryEnterHive(Lnet/minecraft/entity/Entity;ZI)V", at = @At("TAIL"))
    private void vanillaBackport$emitBeeEnter(Entity entity, boolean hasNectar, int ticksInHive, CallbackInfo ci) {
        BeehiveBlockEntity self = (BeehiveBlockEntity) (Object) this;
        if (entity.isRemoved() && self.getWorld() != null && !self.getWorld().isClient) {
            ((WorldGameEventExt) self.getWorld()).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    self.getPos(),
                    GameEventContext.of(entity, self.getCachedState())
            );
        }
    }

    @Inject(method = "releaseBee", at = @At("RETURN"))
    private static void vanillaBackport$emitBeeRelease(World world, BlockPos pos, BlockState state,
                                                       BeehiveBlockEntity.Bee bee, @Nullable List<Entity> entities,
                                                       BeehiveBlockEntity.BeeState beeState, @Nullable BlockPos flowerPos,
                                                       CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(state)
            );
        }
    }
}
