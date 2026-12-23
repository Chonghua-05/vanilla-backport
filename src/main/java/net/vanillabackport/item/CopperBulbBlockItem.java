package net.vanillabackport.item;

import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.vanillabackport.virtual.VirtualItemMapping;

public class CopperBulbBlockItem extends BlockItem implements ServerVirtualItem {
    public static final int CLIENT_MODEL_DATA = 170002;
    public static final String CLIENT_DISPLAY_NAME = "铜灯";

    public CopperBulbBlockItem(net.minecraft.block.Block block, Item.Settings settings) {
        super(block, settings);
    }

    @Override
    public Item getClientItem() {
        return Items.CUT_COPPER;
    }

    @Override
    public int getClientModelData() {
        return CLIENT_MODEL_DATA;
    }

    @Override
    public String getClientDisplayName() {
        return CLIENT_DISPLAY_NAME;
    }

    @Override
    public ItemStack createClientStack(ItemStack serverStack) {
        return VirtualItemMapping.toClientStack(serverStack);
    }
}
