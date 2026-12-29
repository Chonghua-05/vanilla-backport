package net.vanillabackport.virtual;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.vanillabackport.item.ServerVirtualItem;

/**
 * Item disguise/restore helpers. The hidden NBT marker uses a non-namespaced
 * key ("VanillaBackportItem") exactly as specified, and stores the real item's
 * string id so creative round-trips can be restored without trusting any other
 * client supplied data.
 *
 * <p>All disguise/restore operations deep-copy NBT first. The server's real
 * {@link ItemStack} and its NBT are never modified in place.
 */
public final class VirtualItemMapping {
    public static final String MARKER_KEY = "VanillaBackportItem";
    public static final String CUSTOM_MODEL_DATA_KEY = "CustomModelData";
    private static final int MAX_NESTING_DEPTH = 16;

    private VirtualItemMapping() {
    }

    public static boolean isVirtual(Item item) {
        return item instanceof ServerVirtualItem;
    }

    public static boolean isVirtual(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ServerVirtualItem;
    }

    /** Item to use on the wire for a non-mod client. */
    public static Item getClientItem(Item serverItem) {
        if (serverItem instanceof ServerVirtualItem) {
            return ((ServerVirtualItem) serverItem).getClientItem();
        }
        return serverItem;
    }

    /** Item raw id to use on the wire for a non-mod client. */
    public static int getClientRawItemId(Item serverItem) {
        Item clientItem = getClientItem(serverItem);
        if (clientItem == serverItem) {
            return Item.getRawId(serverItem);
        }
        return Item.getRawId(clientItem);
    }

    /**
     * Converts a real server stack into the wire representation for non-mod clients.
     * - Virtual items are replaced by their vanilla disguise.
     * - Vanilla container items (shulker boxes, bundles, ...) keep their id/count but
     *   get a deep-copied NBT whose nested Items are recursively disguised.
     * The original stack is never mutated; the original reference is returned when
     * no change is needed.
     */
    public static ItemStack toClientStack(ItemStack serverStack) {
        if (serverStack == null || serverStack.isEmpty()) {
            return serverStack;
        }
        if (isVirtual(serverStack)) {
            return buildClientStack((ServerVirtualItem) serverStack.getItem(), serverStack.getItem(), serverStack, 0);
        }
        if (serverStack.hasNbt()) {
            NbtCompound originalTag = serverStack.getNbt();
            NbtCompound mappedTag = disguiseNestedInItemTag(originalTag, 0);
            if (mappedTag != originalTag) {
                ItemStack copy = new ItemStack(serverStack.getItem(), serverStack.getCount());
                copy.setNbt(mappedTag.copy());
                return copy;
            }
        }
        return serverStack;
    }

    private static ItemStack buildClientStack(ServerVirtualItem virtual, Item sourceItem, ItemStack serverStack, int depth) {
        ItemStack clientStack = new ItemStack(virtual.getClientItem(), serverStack.getCount());
        // Deep copy: never mutate the server stack's NBT.
        NbtCompound nbt = serverStack.hasNbt() ? serverStack.getNbt().copy() : new NbtCompound();
        nbt = disguiseNestedInItemTag(nbt, depth + 1);

        // Strip any previous disguise metadata before applying ours.
        nbt.remove(MARKER_KEY);
        nbt.remove(CUSTOM_MODEL_DATA_KEY);
        nbt.putInt(CUSTOM_MODEL_DATA_KEY, virtual.getClientModelData());
        nbt.putString(MARKER_KEY, Registry.ITEM.getId(sourceItem).toString());
        clientStack.setNbt(nbt);
        if (!serverStack.hasCustomName()) {
            clientStack.setCustomName(new LiteralText(virtual.getClientDisplayName()).setStyle(Style.EMPTY.withItalic(false)));
        }
        return clientStack;
    }

    /**
     * Maps nested containers inside a copied top-level item tag:
     * {@code BlockEntityTag.Items} (shulker boxes / other container items) and
     * root-level {@code Items} (bundles). Returns the original when unchanged,
     * otherwise a modified copy.
     */
    public static NbtCompound disguiseNestedInItemTag(NbtCompound tag, int depth) {
        if (tag == null || depth > MAX_NESTING_DEPTH) {
            return tag;
        }
        NbtCompound result = tag;
        if (result.contains("BlockEntityTag", NbtElement.COMPOUND_TYPE)) {
            NbtCompound blockEntityTag = result.getCompound("BlockEntityTag");
            NbtCompound mapped = mapContainerItems(blockEntityTag, depth + 1);
            if (mapped != blockEntityTag) {
                result = result.copy();
                result.put("BlockEntityTag", mapped);
            }
        }
        // Bundle contents live directly in a root-level Items list of the item tag.
        return mapContainerItems(result, depth + 1);
    }

    /**
     * Returns {@code container} unchanged if its {@code Items} list has no custom
     * items; otherwise returns a deep copy whose entries are disguised.
     */
    public static NbtCompound mapContainerItems(NbtCompound container, int depth) {
        if (container == null || depth > MAX_NESTING_DEPTH || !container.contains("Items", NbtElement.LIST_TYPE)) {
            return container;
        }
        NbtList items = container.getList("Items", NbtElement.COMPOUND_TYPE);
        NbtList mappedList = null;
        for (int i = 0; i < items.size(); i++) {
            NbtCompound entry = items.getCompound(i);
            NbtCompound mappedEntry = mapItemEntry(entry, depth + 1);
            if (mappedEntry != entry || mappedList != null) {
                if (mappedList == null) {
                    mappedList = new NbtList();
                    for (int j = 0; j < i; j++) {
                        mappedList.add(items.getCompound(j).copy());
                    }
                }
                mappedList.add(mappedEntry == entry ? entry.copy() : mappedEntry);
            }
        }
        if (mappedList == null) {
            return container;
        }
        NbtCompound copy = container.copy();
        copy.put("Items", mappedList);
        return copy;
    }

    /**
     * Maps a single serialized ItemStack entry ({@code id}, {@code Count},
     * {@code tag}, optional {@code Slot}). Returns the original when unchanged.
     */
    public static NbtCompound mapItemEntry(NbtCompound entry, int depth) {
        if (entry == null || depth > MAX_NESTING_DEPTH || !entry.contains("id", NbtElement.STRING_TYPE)) {
            return entry;
        }
        ItemStack stack = ItemStack.fromNbt(entry);
        if (stack.isEmpty()) {
            return entry;
        }
        Item item = stack.getItem();
        if (item instanceof ServerVirtualItem) {
            ItemStack disguised = buildClientStack((ServerVirtualItem) item, item, stack, depth + 1);
            NbtCompound copy = entry.copy();
            copy.putString("id", Registry.ITEM.getId(disguised.getItem()).toString());
            copy.putByte("Count", (byte) disguised.getCount());
            if (disguised.hasNbt()) {
                copy.put("tag", disguised.getNbt().copy());
            } else {
                copy.remove("tag");
            }
            return copy;
        }
        if (stack.hasNbt()) {
            NbtCompound originalTag = stack.getNbt();
            NbtCompound mappedTag = disguiseNestedInItemTag(originalTag, depth + 1);
            if (mappedTag != originalTag) {
                NbtCompound copy = entry.copy();
                copy.put("tag", mappedTag);
                return copy;
            }
        }
        return entry;
    }

    /**
     * Restores a disguised stack received back from a non-mod client (for example
     * through the creative inventory). The stack count is preserved, and nested
     * shulker box / bundle contents are restored recursively. If the stack is not
     * a valid disguise, it is returned unchanged.
     */
    public static ItemStack restoreFromClient(ItemStack clientStack) {
        if (clientStack == null || clientStack.isEmpty()) {
            return clientStack;
        }
        NbtCompound nbt = clientStack.getNbt();
        if (nbt == null) {
            return clientStack;
        }
        if (!nbt.contains(MARKER_KEY, NbtElement.STRING_TYPE)) {
            // Vanilla container/bundle returned from a non-mod client: restore any
            // disguised items nested inside BlockEntityTag.Items / root Items.
            NbtCompound restoredNested = restoreNestedInItemTag(nbt, 0);
            if (restoredNested != nbt) {
                ItemStack restoredContainer = new ItemStack(clientStack.getItem(), clientStack.getCount());
                restoredContainer.setNbt(restoredNested.copy());
                return restoredContainer;
            }
            return clientStack;
        }
        Identifier id = Identifier.tryParse(nbt.getString(MARKER_KEY));
        if (id == null) {
            return clientStack;
        }
        Item realItem = Registry.ITEM.get(id);
        if (!(realItem instanceof ServerVirtualItem)) {
            return clientStack;
        }
        ServerVirtualItem virtual = (ServerVirtualItem) realItem;
        ItemStack restored = new ItemStack(realItem, clientStack.getCount());
        NbtCompound restoredNbt = nbt.copy();
        removeDisguiseFields(restoredNbt, virtual);
        restoredNbt = restoreNestedInItemTag(restoredNbt, 1);
        if (!restoredNbt.isEmpty()) {
            restored.setNbt(restoredNbt);
        }
        return restored;
    }

    private static void removeDisguiseFields(NbtCompound nbt, ServerVirtualItem virtual) {
        nbt.remove(MARKER_KEY);
        if (nbt.contains(CUSTOM_MODEL_DATA_KEY, NbtElement.INT_TYPE)
                && nbt.getInt(CUSTOM_MODEL_DATA_KEY) == virtual.getClientModelData()) {
            nbt.remove(CUSTOM_MODEL_DATA_KEY);
        }
        if (nbt.contains("display", NbtElement.COMPOUND_TYPE)) {
            NbtCompound display = nbt.getCompound("display");
            if (display.contains("Name", NbtElement.STRING_TYPE)
                    && display.getString("Name").equals(disguiseNameJson(virtual))) {
                display.remove("Name");
            }
            if (display.isEmpty()) {
                nbt.remove("display");
            }
        }
    }

    private static String disguiseNameJson(ServerVirtualItem virtual) {
        return Text.Serializer.toJson(new LiteralText(virtual.getClientDisplayName()).setStyle(Style.EMPTY.withItalic(false)));
    }

    /** Restores nested container contents inside a copied item tag. */
    public static NbtCompound restoreNestedInItemTag(NbtCompound tag, int depth) {
        if (tag == null || depth > MAX_NESTING_DEPTH) {
            return tag;
        }
        NbtCompound result = tag;
        if (result.contains("BlockEntityTag", NbtElement.COMPOUND_TYPE)) {
            NbtCompound blockEntityTag = result.getCompound("BlockEntityTag");
            NbtCompound restored = restoreContainerItems(blockEntityTag, depth + 1);
            if (restored != blockEntityTag) {
                result = result.copy();
                result.put("BlockEntityTag", restored);
            }
        }
        return restoreContainerItems(result, depth + 1);
    }

    private static NbtCompound restoreContainerItems(NbtCompound container, int depth) {
        if (container == null || depth > MAX_NESTING_DEPTH || !container.contains("Items", NbtElement.LIST_TYPE)) {
            return container;
        }
        NbtList items = container.getList("Items", NbtElement.COMPOUND_TYPE);
        NbtList restoredList = null;
        for (int i = 0; i < items.size(); i++) {
            NbtCompound entry = items.getCompound(i);
            NbtCompound restoredEntry = restoreItemEntry(entry, depth + 1);
            if (restoredEntry != entry || restoredList != null) {
                if (restoredList == null) {
                    restoredList = new NbtList();
                    for (int j = 0; j < i; j++) {
                        restoredList.add(items.getCompound(j).copy());
                    }
                }
                restoredList.add(restoredEntry == entry ? entry.copy() : restoredEntry);
            }
        }
        if (restoredList == null) {
            return container;
        }
        NbtCompound copy = container.copy();
        copy.put("Items", restoredList);
        return copy;
    }

    private static NbtCompound restoreItemEntry(NbtCompound entry, int depth) {
        if (entry == null || depth > MAX_NESTING_DEPTH || !entry.contains("id", NbtElement.STRING_TYPE)) {
            return entry;
        }
        if (!entry.contains("tag", NbtElement.COMPOUND_TYPE)) {
            return entry;
        }
        NbtCompound tag = entry.getCompound("tag");
        if (tag.contains(MARKER_KEY, NbtElement.STRING_TYPE)) {
            Identifier realId = Identifier.tryParse(tag.getString(MARKER_KEY));
            Item realItem = realId == null ? null : Registry.ITEM.get(realId);
            if (realItem instanceof ServerVirtualItem) {
                ServerVirtualItem virtual = (ServerVirtualItem) realItem;
                NbtCompound restoredTag = tag.copy();
                removeDisguiseFields(restoredTag, virtual);
                restoredTag = restoreNestedInItemTag(restoredTag, depth + 1);
                NbtCompound copy = entry.copy();
                copy.putString("id", Registry.ITEM.getId(realItem).toString());
                if (restoredTag.isEmpty()) {
                    copy.remove("tag");
                } else {
                    copy.put("tag", restoredTag);
                }
                return copy;
            }
        }
        NbtCompound restoredTag = restoreNestedInItemTag(tag, depth + 1);
        if (restoredTag != tag) {
            NbtCompound copy = entry.copy();
            copy.put("tag", restoredTag);
            return copy;
        }
        return entry;
    }
}
