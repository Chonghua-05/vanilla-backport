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
 * Remaps custom block/item references embedded in block entity NBT before it
 * is sent to non-mod clients:
 *   - {@code blockState} compound (moving piston block entity): vanilla block
 *     name/properties instead of {@code minecraft:mud} / {@code minecraft:copper_bulb};
 *   - {@code Items} list entries (campfire block entity and nested containers):
 *     disguised item ids with the same display name / CustomModelData / marker
 *     as normal stacks, including nested shulker box / bundle contents.
 * Returns the original compound when nothing changed, otherwise a deep copy.
 */
public final class VirtualNbtMapper {
    private VirtualNbtMapper() {
    }

    public static NbtCompound mapBlockEntityNbt(NbtCompound nbt) {
        if (nbt == null) {
            return null;
        }
        NbtCompound result = nbt;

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
                            result = result.copy();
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
