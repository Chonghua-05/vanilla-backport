package net.vanillabackport.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CreativeInventoryActionC2SPacket;
import net.minecraft.network.packet.c2s.play.CraftRequestC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.vanillabackport.network.RecipeFilter;
import net.vanillabackport.network.VanillaBackportHandshake;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.vanillabackport.virtual.VirtualItemMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Restores disguised stacks that a non-mod client echoes back to the server.
 * Creative inventory sync is the critical path (middle-click clone, drag,
 * creative drop); click-slot cursor/modified stacks are restored as well so
 * the screen handler's "previous stack" tracking stays consistent.
 */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class ServerPlayNetworkHandlerMixin {
    @Shadow
    public ServerPlayerEntity player;

    /**
     * A non-mod client never receives hidden recipes, so it cannot legitimately
     * request them. Ignore such requests instead of answering with a
     * CraftFailedResponseS2CPacket that would echo the custom recipe id.
     */
    @Inject(method = "onCraftRequest", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$ignoreHiddenRecipeRequest(CraftRequestC2SPacket packet, CallbackInfo ci) {
        if (RecipeFilter.isHiddenRecipeId(packet.getRecipe()) && this.player != null
                && !VanillaBackportHandshake.hasClientMod(this.player.networkHandler.getConnection())) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "onCreativeInventoryAction",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/packet/c2s/play/CreativeInventoryActionC2SPacket;getItemStack()Lnet/minecraft/item/ItemStack;")
    )
    private ItemStack vanillaBackport$restoreCreativeStack(CreativeInventoryActionC2SPacket packet) {
        return VirtualItemMapping.restoreFromClient(packet.getItemStack());
    }

    @Redirect(
            method = "onClickSlot",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/packet/c2s/play/ClickSlotC2SPacket;getStack()Lnet/minecraft/item/ItemStack;")
    )
    private ItemStack vanillaBackport$restoreCursorStack(ClickSlotC2SPacket packet) {
        return VirtualItemMapping.restoreFromClient(packet.getStack());
    }

    @Redirect(
            method = "onClickSlot",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/packet/c2s/play/ClickSlotC2SPacket;getModifiedStacks()Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;")
    )
    private Int2ObjectMap<ItemStack> vanillaBackport$restoreModifiedStacks(ClickSlotC2SPacket packet) {
        Int2ObjectMap<ItemStack> modified = packet.getModifiedStacks();
        for (Int2ObjectMap.Entry<ItemStack> entry : modified.int2ObjectEntrySet()) {
            ItemStack restored = VirtualItemMapping.restoreFromClient(entry.getValue());
            if (restored != entry.getValue()) {
                entry.setValue(restored);
            }
        }
        return modified;
    }
}
