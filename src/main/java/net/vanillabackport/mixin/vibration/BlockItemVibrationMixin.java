package net.vanillabackport.mixin.vibration;

import net.minecraft.entity.Entity;
import net.minecraft.item.BlockItem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Attaches the placed {@code BlockState} to {@code BLOCK_PLACE} so placing wool
 * or carpets is silenced via {@code #minecraft:dampens_vibrations}, while
 * keeping exact emission timing right before {@code stack.decrement(1)} for
 * sound suppression parity.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemVibrationMixin {
    @Redirect(
            method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;emitGameEvent(Lnet/minecraft/entity/Entity;Lnet/minecraft/world/event/GameEvent;Lnet/minecraft/util/math/BlockPos;)V")
    )
    private void vanillaBackport$emitBlockPlaceWithState(World world, @Nullable Entity entity, GameEvent event, BlockPos pos) {
        ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                event,
                pos,
                GameEventContext.of(entity, world.getBlockState(pos))
        );
    }
}
