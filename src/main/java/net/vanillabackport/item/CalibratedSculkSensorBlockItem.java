package net.vanillabackport.item;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/**
 * Virtual {@link BlockItem} for {@code minecraft:calibrated_sculk_sensor}.
 * Disguised on non-mod clients as {@link Items#SCULK_SENSOR} with
 * {@code CustomModelData = 170003} for optional resource packs.
 */
public class CalibratedSculkSensorBlockItem extends BlockItem implements ServerVirtualItem {
    public static final int CLIENT_MODEL_DATA = 170003;
    public static final String CLIENT_DISPLAY_NAME = "校频幽匿感测体";

    public CalibratedSculkSensorBlockItem(Block block, Item.Settings settings) {
        super(block, settings);
    }

    @Override
    public Item getClientItem() {
        return Items.SCULK_SENSOR;
    }

    @Override
    public int getClientModelData() {
        return CLIENT_MODEL_DATA;
    }

    @Override
    public String getClientDisplayName() {
        return CLIENT_DISPLAY_NAME;
    }
}
