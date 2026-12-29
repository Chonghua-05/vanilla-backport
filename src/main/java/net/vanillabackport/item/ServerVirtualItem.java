package net.vanillabackport.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.vanillabackport.virtual.VirtualItemMapping;

/**
 * Implemented by items that physically exist on the server under their real
 * {@code minecraft:} identity, but are disguised as a vanilla item for clients
 * without this mod.
 */
public interface ServerVirtualItem {
    /** Pure-vanilla 1.17.1 item used for the wire representation. */
    Item getClientItem();

    /** Value written to the root {@code CustomModelData} NBT tag for resource packs. */
    int getClientModelData();

    /** Literal display name shown on non-mod clients (which cannot translate our keys). */
    String getClientDisplayName();

    /**
     * Builds the disguised stack. The real stack is never mutated.
     */
    default ItemStack createClientStack(ItemStack serverStack) {
        return VirtualItemMapping.toClientStack(serverStack);
    }
}
