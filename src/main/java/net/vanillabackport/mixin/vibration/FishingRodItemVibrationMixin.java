package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.Entity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Aligns {@link FishingRodItem} with 1.20.1:
 * casting emits {@code ITEM_INTERACT_START} (freq 0, silent to sculk sensors)
 * and reeling in emits {@code ITEM_INTERACT_FINISH} (freq 3, ignored while sneaking).
 */
@Mixin(FishingRodItem.class)
public abstract class FishingRodItemVibrationMixin {
    @Redirect(
            method = "use",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;emitGameEvent(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/entity/Entity;)V")
    )
    private void vanillaBackport$remapFishingRodEvents(World world, @Nullable Entity entity, GameEvent event, Entity emitter) {
        GameEvent mapped = event;
        if (event == GameEvent.FISHING_ROD_CAST) {
            mapped = VanillaBackportGameEvents.ITEM_INTERACT_START;
        } else if (event == GameEvent.FISHING_ROD_REEL_IN) {
            mapped = VanillaBackportGameEvents.ITEM_INTERACT_FINISH;
        }
        ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                mapped,
                emitter.getPos(),
                GameEventContext.of(entity)
        );
    }
}
