package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.entity.vehicle.StorageMinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Emits 1.20.1 {@code CONTAINER_CLOSE} (freq 9) when a player closes a chest or
 * hopper minecart inventory.
 */
@Mixin(StorageMinecartEntity.class)
public abstract class StorageMinecartEntityVibrationMixin extends AbstractMinecartEntity implements Inventory {
    protected StorageMinecartEntityVibrationMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Override
    public void onClose(PlayerEntity player) {
        if (!this.world.isClient) {
            ((WorldGameEventExt) this.world).vanillaBackport$emitGameEvent(
                    GameEvent.CONTAINER_CLOSE,
                    this.getPos(),
                    GameEventContext.of(player)
            );
        }
    }
}
