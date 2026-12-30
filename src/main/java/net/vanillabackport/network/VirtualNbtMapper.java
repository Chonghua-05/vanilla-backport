package net.vanillabackport.network;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.vanillabackport.virtual.ServerVirtualBlock;
import net.vanillabackport.virtual.VirtualBlockMapping;
import net.vanillabackport.virtual.VirtualItemMapping;

/**
 * Remaps custom block/item/block-entity references embedded in block entity NBT
 * before it is sent to non-mod clients:
 *   - {@code id} string ({@code minecraft:calibrated_sculk_sensor} ->
 *     {@code minecraft:sculk_sensor}) and stripping server-only {@code listener}
 *     vibration data that may reference 1.20 {@code GameEvent} ids;
 *   - {@code blockState} compound (moving piston block entity): vanilla block
 *     name/properties instead of virtual block ids;
 *   - {@code Items} list entries (campfire block entity and nested containers):
 *     disguised item ids with the same display name / CustomModelData / marker
 *     as normal stacks, including nested shulker box / bundle contents.
 * Returns the original compound when nothing changed, otherwise a deep copy.
 */
public final class VirtualNbtMapper {
    private static final String CALIBRATED_SCULK_SENSOR_BE_ID = "minecraft:calibrated_sculk_sensor";
    private static final String SCULK_SENSOR_BE_ID = "minecraft:sculk_sensor";

    private VirtualNbtMapper() {
    }

    public static NbtCompound mapBlockEntityNbt(NbtCompound nbt) {
        if (nbt == null) {
            return null;
        }
        NbtCompound result = nbt;

        if (nbt.contains("id", NbtElement.STRING_TYPE)) {
            String beId = nbt.getString("id");
            boolean isCalibrated = CALIBRATED_SCULK_SENSOR_BE_ID.equals(beId);
            boolean isSculk = isCalibrated || SCULK_SENSOR_BE_ID.equals(beId);
            if (isCalibrated || (isSculk && nbt.contains("listener"))) {
                result = result.copy();
                if (isCalibrated) {
                    result.putString("id", SCULK_SENSOR_BE_ID);
                }
                result.remove("listener");
            }
        }

        if (nbt.contains("blockState", NbtElement.COMPOUND_TYPE)) {
            NbtCompound stateTag = nbt.getCompound("blockState");
            if (stateTag.contains("Name", NbtElement.STRING_TYPE)) {
                Identifier id = Identifier.tryParse(stateTag.getString("Name"));
                if (id != null) {
                    Block block = Registry.BLOCK.get(id);
                    if (block instanceof ServerVirtualBlock) {
                        try {
                            BlockState realState = NbtHelper.toBlockState(stateTag);
                            BlockState clientState = VirtualBlockMapping.getClientBlockState(realState);
                            if (result == nbt) {
                                result = result.copy();
                            }
                            result.put("blockState", NbtHelper.fromBlockState(clientState));
                        } catch (Exception ignored) {
                            // Should never happen for our own blocks; leave NBT untouched on failure.
                        }
                    }
                }
            }
        }

        NbtCompound mappedItems = VirtualItemMapping.mapContainerItems(result, 0);
        if (mappedItems != result) {
            result = mappedItems;
        }
        return result;
    }
}
