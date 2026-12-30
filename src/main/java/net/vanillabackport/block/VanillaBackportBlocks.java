package net.vanillabackport.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.Material;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.enums.SculkSensorPhase;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.vanillabackport.VanillaBackport;

/**
 * Real server-side registration under the {@code minecraft:} namespace.
 *
 * <p>Blocks are appended after all vanilla blocks and their states are appended
 * to {@link Block#STATE_IDS} after all vanilla states. No vanilla raw id is
 * ever shifted or removed.
 */
public final class VanillaBackportBlocks {
    public static final Identifier MUD_ID = new Identifier("minecraft", "mud");
    public static final Identifier COPPER_BULB_ID = new Identifier("minecraft", "copper_bulb");
    public static final Identifier CALIBRATED_SCULK_SENSOR_ID = new Identifier("minecraft", "calibrated_sculk_sensor");

    public static final MudBlock MUD = new MudBlock(
            AbstractBlock.Settings.of(Material.SOIL, MapColor.GRAY)
                    .strength(0.5F, 0.5F)
                    .solidBlock((state, world, pos) -> true)
                    .suffocates((state, world, pos) -> true)
                    .blockVision((state, world, pos) -> true)
                    .sounds(BlockSoundGroup.ROOTED_DIRT)
    );

    public static final CopperBulbBlock COPPER_BULB = new CopperBulbBlock(
            AbstractBlock.Settings.of(Material.METAL, MapColor.ORANGE)
                    .requiresTool()
                    .strength(3.0F, 6.0F)
                    .sounds(BlockSoundGroup.COPPER)
                    .luminance(state -> state.get(Properties.LIT) ? 15 : 0)
    );

    public static final CalibratedSculkSensorBlock CALIBRATED_SCULK_SENSOR = new CalibratedSculkSensorBlock(
            AbstractBlock.Settings.of(Material.SCULK, MapColor.CYAN)
                    .strength(1.5F)
                    .sounds(BlockSoundGroup.SCULK_SENSOR)
                    .luminance(state -> 1)
                    .emissiveLighting((state, world, pos) -> SculkSensorBlock.getPhase(state) == SculkSensorPhase.ACTIVE)
    );

    private VanillaBackportBlocks() {
    }

    public static void register() {
        // Make sure vanilla Blocks has finished its static init and populated STATE_IDS first.
        Blocks.AIR.getDefaultState();

        registerBlock(MUD_ID, MUD);
        registerBlock(COPPER_BULB_ID, COPPER_BULB);
        registerBlock(CALIBRATED_SCULK_SENSOR_ID, CALIBRATED_SCULK_SENSOR);
    }

    private static void registerBlock(Identifier id, Block block) {
        Registry.register(Registry.BLOCK, id, block);
        // Blocks' static initializer normally does this for vanilla blocks; our blocks
        // are registered later, so append their states after all vanilla state ids.
        int firstStateId = -1;
        int lastStateId = -1;
        for (BlockState state : block.getStateManager().getStates()) {
            Block.STATE_IDS.add(state);
            state.initShapeCache();
            int stateId = Block.getRawIdFromState(state);
            if (firstStateId < 0) {
                firstStateId = stateId;
            }
            lastStateId = stateId;
        }
        VanillaBackport.LOGGER.info("Registered block {} (blockRawId={}, stateRawIds={}..{})",
                id, Registry.BLOCK.getRawId(block), firstStateId, lastStateId);
    }
}
