package net.vanillabackport.network;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.tag.TagGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.mixin.TagGroupSerializedMixin;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.virtual.VirtualBlockMapping;
import net.vanillabackport.virtual.VirtualItemMapping;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Strips raw ids of virtual blocks/items/game events from serialized tag groups
 * sent to non-mod clients. Works on a copy; the original packet data is
 * untouched, so mod clients still receive complete tag contents.
 */
public final class TagFilter {
    private TagFilter() {
    }

    public static Map<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> filter(
            Map<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> groups) {
        Map<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> result = new LinkedHashMap<>();
        for (Map.Entry<RegistryKey<? extends Registry<?>>, TagGroup.Serialized> entry : groups.entrySet()) {
            RegistryKey<? extends Registry<?>> key = entry.getKey();
            TagGroup.Serialized serialized = entry.getValue();
            if (key == Registry.BLOCK_KEY) {
                result.put(key, filterSerialized(serialized, rawId -> {
                    Block block = Registry.BLOCK.get(rawId);
                    return block != null && VirtualBlockMapping.isVirtual(block);
                }));
            } else if (key == Registry.ITEM_KEY) {
                result.put(key, filterSerialized(serialized, rawId -> {
                    Item item = Registry.ITEM.get(rawId);
                    return item != null && VirtualItemMapping.isVirtual(item);
                }));
            } else if (key == Registry.GAME_EVENT_KEY) {
                result.put(key, filterSerialized(serialized, rawId -> {
                    GameEvent event = Registry.GAME_EVENT.get(rawId);
                    return VanillaBackportGameEvents.isVirtual(event);
                }));
            } else {
                result.put(key, serialized);
            }
        }
        return result;
    }

    private static TagGroup.Serialized filterSerialized(TagGroup.Serialized serialized,
                                                         java.util.function.IntPredicate isVirtual) {
        Map<Identifier, IntList> source = ((TagGroupSerializedMixin) (Object) serialized).vanillaBackport$getContents();
        Map<Identifier, IntList> filtered = new LinkedHashMap<>();
        for (Map.Entry<Identifier, IntList> entry : source.entrySet()) {
            IntList cleaned = new IntArrayList(entry.getValue().size());
            for (int i = 0; i < entry.getValue().size(); i++) {
                int rawId = entry.getValue().getInt(i);
                if (!isVirtual.test(rawId)) {
                    cleaned.add(rawId);
                }
            }
            if (!cleaned.isEmpty() || entry.getValue().isEmpty()) {
                filtered.put(entry.getKey(), cleaned);
            }
        }
        return TagGroupSerializedMixin.vanillaBackport$create(filtered);
    }
}
