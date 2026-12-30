package net.vanillabackport.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.GameEventDispatchHelper;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/**
 * Routes server-side {@link World#emitGameEvent} through 1.20.1's
 * {@link GameEventDispatchHelper} and attaches the broken {@link BlockState}
 * context in {@link World#breakBlock} so wool/carpets dampen destruction
 * vibrations.
 */
@Mixin(World.class)
public abstract class WorldMixin implements WorldGameEventExt {
    @Override
    public void vanillaBackport$emitGameEvent(GameEvent event, Vec3d pos, GameEventContext context) {
        if ((Object) this instanceof ServerWorld) {
            GameEventDispatchHelper.dispatch((ServerWorld) (Object) this, event, pos, context, event.getRange());
        }
    }

    @Inject(
            method = "emitGameEvent(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/util/math/BlockPos;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void vanillaBackport$dispatchWith120System(@Nullable Entity entity, GameEvent event,
                                                       BlockPos pos, int range, CallbackInfo ci) {
        if ((Object) this instanceof ServerWorld) {
            GameEventDispatchHelper.dispatch(
                    (ServerWorld) (Object) this,
                    event,
                    Vec3d.ofCenter(pos),
                    GameEventContext.of(entity),
                    range
            );
            ci.cancel();
        }
    }

    @Inject(
            method = "breakBlock(Lnet/minecraft/util/math/BlockPos;ZLnet/minecraft/entity/Entity;I)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;emitGameEvent(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/util/math/BlockPos;)V"
            ),
            cancellable = true,
            locals = LocalCapture.CAPTURE_FAILHARD
    )
    private void vanillaBackport$breakBlockWithStateContext(BlockPos pos, boolean drop,
                                                            @Nullable Entity breakingEntity, int maxUpdateDepth,
                                                            CallbackInfoReturnable<Boolean> cir,
                                                            BlockState blockState, FluidState fluidState, boolean bl) {
        this.vanillaBackport$emitGameEvent(
                GameEvent.BLOCK_DESTROY,
                pos,
                GameEventContext.of(breakingEntity, blockState)
        );
        cir.setReturnValue(bl);
    }
}
