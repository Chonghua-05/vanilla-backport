package net.vanillabackport.mixin.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.VanillaBackportTags;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aligns {@link Entity} vibration emissions with 1.20.1:
 * <ul>
 *   <li>{@code STEP} and {@code HIT_GROUND} emit at exact {@link Vec3d} position
 *       with {@code affectedState} and check {@code #minecraft:dampens_vibrations}
 *       (including carpets at the entity's feet);</li>
 *   <li>{@code addPassenger} / {@code removePassenger} emit {@code ENTITY_MOUNT} (6)
 *       and {@code ENTITY_DISMOUNT} (5).</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityVibrationMixin {
    @Shadow
    public World world;

    @Shadow
    public abstract Vec3d getPos();

    @Shadow
    public abstract BlockPos getBlockPos();

    @Shadow
    public abstract BlockPos getLandingPos();

    @Redirect(
            method = "move",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;emitGameEvent(Lnet/minecraft/world/event/GameEvent;)V")
    )
    private void vanillaBackport$emitStepOrSwimWithContext(Entity self, GameEvent event) {
        if (event == GameEvent.STEP) {
            BlockState feetState = this.world.getBlockState(this.getBlockPos());
            if (VanillaBackportTags.isDampeningBlock(feetState)) {
                return;
            }
            BlockState belowState = this.world.getBlockState(this.getLandingPos());
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    GameEvent.STEP,
                    this.getPos(),
                    GameEventContext.of(self, belowState)
            );
            return;
        }
        ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                event,
                this.getPos(),
                GameEventContext.of(self)
        );
    }

    @Redirect(
            method = "fall",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;emitGameEvent(Lnet/minecraft/world/event/GameEvent;)V")
    )
    private void vanillaBackport$emitHitGroundWithContext(Entity self, GameEvent event,
                                                          double heightDifference, boolean onGround,
                                                          BlockState landedState, BlockPos landedPosition) {
        BlockState feetState = this.world.getBlockState(this.getBlockPos());
        if (VanillaBackportTags.isDampeningBlock(feetState)) {
            return;
        }
        ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                event,
                this.getPos(),
                GameEventContext.of(self, landedState)
        );
    }

    @Inject(method = "addPassenger", at = @At("TAIL"))
    private void vanillaBackport$emitEntityMount(Entity passenger, CallbackInfo ci) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.ENTITY_MOUNT,
                    this.getPos(),
                    GameEventContext.of(passenger)
            );
        }
    }

    @Inject(method = "removePassenger", at = @At("TAIL"))
    private void vanillaBackport$emitEntityDismount(Entity passenger, CallbackInfo ci) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.ENTITY_DISMOUNT,
                    this.getPos(),
                    GameEventContext.of(passenger)
            );
        }
    }
}
