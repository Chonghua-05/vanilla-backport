package net.vanillabackport.mixin.vibration;

import net.minecraft.block.entity.CampfireBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityVibrationMixin {
    @Inject(method = "addItem", at = @At("RETURN"))
    private void vanillaBackport$emitAddItem(ItemStack item, int integer, CallbackInfoReturnable<Boolean> cir) {
        CampfireBlockEntity self = (CampfireBlockEntity) (Object) this;
        if (cir.getReturnValueZ() && self.getWorld() != null && !self.getWorld().isClient) {
            ((WorldGameEventExt) self.getWorld()).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    self.getPos(),
                    GameEventContext.of(self.getCachedState())
            );
        }
    }
}
