package net.vanillabackport.block.entity;

import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.vanillabackport.VanillaBackport;
import net.vanillabackport.block.VanillaBackportBlocks;

/**
 * Registers custom {@link BlockEntityType} entries under the {@code minecraft:}
 * namespace so saved chunks are directly upgradeable to vanilla 1.20+.
 */
public final class VanillaBackportBlockEntities {
    public static final Identifier CALIBRATED_SCULK_SENSOR_ID =
            new Identifier("minecraft", "calibrated_sculk_sensor");

    public static BlockEntityType<CalibratedSculkSensorBlockEntity> CALIBRATED_SCULK_SENSOR;

    private VanillaBackportBlockEntities() {
    }

    public static void register() {
        // Ensure vanilla BlockEntityType static init finishes first.
        BlockEntityType.SCULK_SENSOR.supports(VanillaBackportBlocks.MUD.getDefaultState());

        CALIBRATED_SCULK_SENSOR = Registry.register(
                Registry.BLOCK_ENTITY_TYPE,
                CALIBRATED_SCULK_SENSOR_ID,
                BlockEntityType.Builder.create(
                        CalibratedSculkSensorBlockEntity::new,
                        VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR
                ).build(null)
        );
        VanillaBackport.LOGGER.info("Registered block entity type {} (rawId={})",
                CALIBRATED_SCULK_SENSOR_ID, Registry.BLOCK_ENTITY_TYPE.getRawId(CALIBRATED_SCULK_SENSOR));
    }
}
