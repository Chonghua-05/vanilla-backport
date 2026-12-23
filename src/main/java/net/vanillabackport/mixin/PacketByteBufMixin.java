package net.vanillabackport.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualItemMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every outbound item stack (inventory, slots, equipment, item entities,
 * trades, advancements, recipes, particles, creative sync, ...) eventually
 * goes through PacketByteBuf.writeItemStack. For non-mod clients we swap
 * virtual items for their vanilla disguise here.
 */
@Mixin(PacketByteBuf.class)
public abstract class PacketByteBufMixin {
    @Inject(method = "writeItemStack", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeDisguisedItemStack(ItemStack stack, CallbackInfoReturnable<PacketByteBuf> cir) {
        if (PacketWriteContext.isVanillaClient() && stack != null && !stack.isEmpty()) {
            // Handles both virtual items and vanilla containers/bundles with nested
            // virtual items. Returns the same stack reference when nothing changes.
            ItemStack disguised = VirtualItemMapping.toClientStack(stack);
            if (disguised != stack) {
                PacketByteBuf self = (PacketByteBuf) (Object) this;
                self.writeItemStack(disguised);
                cir.setReturnValue(self);
            }
        }
    }
}
