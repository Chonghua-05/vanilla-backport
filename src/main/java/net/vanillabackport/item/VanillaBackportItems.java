package net.vanillabackport.item;

import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;
import net.vanillabackport.VanillaBackport;
import net.vanillabackport.block.VanillaBackportBlocks;

public final class VanillaBackportItems {
    public static final MudBlockItem MUD = new MudBlockItem(
            VanillaBackportBlocks.MUD,
            new Item.Settings().group(ItemGroup.BUILDING_BLOCKS)
    );

    public static final CopperBulbBlockItem COPPER_BULB = new CopperBulbBlockItem(
            VanillaBackportBlocks.COPPER_BULB,
            new Item.Settings().group(ItemGroup.REDSTONE)
    );

    public static final CalibratedSculkSensorBlockItem CALIBRATED_SCULK_SENSOR = new CalibratedSculkSensorBlockItem(
            VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR,
            new Item.Settings().group(ItemGroup.REDSTONE)
    );

    private VanillaBackportItems() {
    }

    private static void registerItem(Identifier id, Item item) {
        if (item instanceof BlockItem) {
            ((BlockItem) item).appendBlocks(Item.BLOCK_ITEMS, item);
        }
        Registry.register(Registry.ITEM, id, item);
        VanillaBackport.LOGGER.info("Registered item {} (itemRawId={})", id, Item.getRawId(item));
    }

    public static void register() {
        registerItem(VanillaBackportBlocks.MUD_ID, MUD);
        registerItem(VanillaBackportBlocks.COPPER_BULB_ID, COPPER_BULB);
        registerItem(VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR_ID, CALIBRATED_SCULK_SENSOR);
    }
}
