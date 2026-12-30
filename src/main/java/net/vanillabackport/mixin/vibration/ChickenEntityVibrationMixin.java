package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ChickenEntity.class)
public abstract class ChickenEntityVibrationMixin {
    @Redirect(
            method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/passive/ChickenEntity;dropItem(Lnet/minecraft/item/ItemConvertible;)Lnet/minecraft/entity/ItemEntity;")
    )
    private ItemEntity vanillaBackport$emitEggPlace(ChickenEntity self, ItemConvertible item) {
        ItemEntity dropped = self.dropItem(item);
        if (!self.world.isClient) {
            ((WorldGameEventExt) self.world).vanillaBackport$emitGameEvent(
                    GameEvent.ENTITY_PLACE,
                    self.getPos(),
                    GameEventContext.of(self)
            );
        }
        return dropped;
    }
}
