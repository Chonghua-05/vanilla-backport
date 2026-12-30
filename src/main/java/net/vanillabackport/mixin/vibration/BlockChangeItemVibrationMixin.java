package net.vanillabackport.mixin.vibration;

import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.HoneycombItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emits 1.20.1 {@code BLOCK_CHANGE} (freq 11) on successful block modification
 * with Axe, Shovel, Hoe, Honeycomb, or Music Disc items.
 */
@Mixin({AxeItem.class, ShovelItem.class, HoeItem.class, HoneycombItem.class, MusicDiscItem.class})
public abstract class BlockChangeItemVibrationMixin {
    @Inject(method = "useOnBlock", at = @At("RETURN"))
    private void vanillaBackport$emitBlockChange(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        World world = context.getWorld();
        if (!world.isClient && cir.getReturnValue().isAccepted()) {
            BlockPos pos = context.getBlockPos();
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    GameEvent.BLOCK_CHANGE,
                    pos,
                    GameEventContext.of(context.getPlayer(), world.getBlockState(pos))
            );
        }
    }
}
