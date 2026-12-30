package net.vanillabackport.vibration;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.ItemTags;
import net.minecraft.tag.Tag;
import net.minecraft.util.Identifier;

/**
 * Dynamic lookup helpers for 1.20 vibration tags loaded from our built-in
 * datapack without mutating vanilla {@code RequiredTagList} registries.
 */
public final class VanillaBackportTags {
    public static final Identifier DAMPENS_VIBRATIONS_ID = new Identifier("minecraft", "dampens_vibrations");
    public static final Identifier VIBRATION_RESONATORS_ID = new Identifier("minecraft", "vibration_resonators");

    private VanillaBackportTags() {
    }

    public static boolean isDampeningBlock(BlockState state) {
        if (state == null) {
            return false;
        }
        Tag<Block> tag = BlockTags.getTagGroup().getTag(DAMPENS_VIBRATIONS_ID);
        if (tag != null) {
            return state.isIn(tag);
        }
        return state.isIn(BlockTags.WOOL) || state.isIn(BlockTags.CARPETS);
    }

    public static boolean isDampeningItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        Tag<Item> tag = ItemTags.getTagGroup().getTag(DAMPENS_VIBRATIONS_ID);
        if (tag != null) {
            return tag.contains(item);
        }
        return ItemTags.WOOL.contains(item) || ItemTags.CARPETS.contains(item);
    }

    public static boolean isVibrationResonator(BlockState state) {
        if (state == null) {
            return false;
        }
        Tag<Block> tag = BlockTags.getTagGroup().getTag(VIBRATION_RESONATORS_ID);
        if (tag != null) {
            return state.isIn(tag);
        }
        return state.isOf(Blocks.AMETHYST_BLOCK);
    }
}
