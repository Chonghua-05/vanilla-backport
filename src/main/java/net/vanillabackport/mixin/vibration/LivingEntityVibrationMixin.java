package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Backports 1.20.1 {@code ITEM_INTERACT_START}, {@code ITEM_INTERACT_FINISH}
 * (freq 3), and {@code ENTITY_DIE} (freq 15) emissions on {@link LivingEntity}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityVibrationMixin extends Entity {
    protected LivingEntityVibrationMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Inject(
            method = "setCurrentHand",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;setLivingFlag(IZ)V", shift = At.Shift.AFTER)
    )
    private void vanillaBackport$emitItemInteractStart(Hand hand, CallbackInfo ci) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.ITEM_INTERACT_START,
                    this.getPos(),
                    GameEventContext.of(this)
            );
        }
    }

    @Inject(
            method = "stopUsingItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/item/ItemStack;onStoppedUsing(Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;I)V",
                    shift = At.Shift.AFTER
            )
    )
    private void vanillaBackport$emitItemInteractFinish(CallbackInfo ci) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.ITEM_INTERACT_FINISH,
                    this.getPos(),
                    GameEventContext.of(this)
            );
        }
    }

    @Inject(
            method = "onDeath",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/entity/LivingEntity;dead:Z",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void vanillaBackport$emitEntityDie(DamageSource source, CallbackInfo ci) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    GameEvent.ENTITY_KILLED,
                    this.getPos(),
                    GameEventContext.of(this)
            );
        }
    }
}
