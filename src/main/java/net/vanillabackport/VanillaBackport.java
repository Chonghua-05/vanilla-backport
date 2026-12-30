package net.vanillabackport;

import net.fabricmc.api.ModInitializer;
import net.minecraft.block.DispenserBlock;
import net.minecraft.item.Items;
import net.vanillabackport.block.VanillaBackportBlocks;
import net.vanillabackport.block.entity.VanillaBackportBlockEntities;
import net.vanillabackport.config.VanillaBackportConfig;
import net.vanillabackport.dispenser.WaterBottleDispenserBehavior;
import net.vanillabackport.item.VanillaBackportItems;
import net.vanillabackport.network.RecipeFilter;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class VanillaBackport implements ModInitializer {
    public static final String MOD_ID = "vanilla_backport";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        VanillaBackportConfig.load();
        VanillaBackportGameEvents.register();
        VanillaBackportBlocks.register();
        VanillaBackportBlockEntities.register();
        VanillaBackportItems.register();
        // Recipe ids that must not be advertised to non-mod clients (recipe + recipe book packets).
        RecipeFilter.getHiddenRecipeIds().add(RecipeFilter.copperBulbRecipeId());
        RecipeFilter.getHiddenRecipeIds().add(RecipeFilter.calibratedSculkSensorRecipeId());

        // Vanilla 1.17.1 has no dispenser behaviour for regular potions (NOOP).
        // Install ours so water bottles convert dirt/coarse dirt/rooted dirt to mud.
        DispenserBlock.registerBehavior(Items.POTION, new WaterBottleDispenserBehavior());

        LOGGER.info("Vanilla Backport initialized (mud, copper_bulb, calibrated_sculk_sensor, 1.20 vibration system)");
    }
}
