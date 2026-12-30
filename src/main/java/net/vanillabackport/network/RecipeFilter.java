package net.vanillabackport.network;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.util.Identifier;
import net.vanillabackport.virtual.VirtualItemMapping;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Identifies recipes that reference any virtual item (as an ingredient or as
 * the result). Such recipes stay fully functional on the server; they are only
 * omitted from the packet sent to non-mod clients.
 */
public final class RecipeFilter {
    private static final Set<Identifier> HIDDEN_RECIPE_IDS = Collections.synchronizedSet(new HashSet<>());

    private RecipeFilter() {
    }

    public static Identifier copperBulbRecipeId() {
        return new Identifier("minecraft", "copper_bulb");
    }

    public static Identifier calibratedSculkSensorRecipeId() {
        return new Identifier("minecraft", "calibrated_sculk_sensor");
    }

    public static Set<Identifier> getHiddenRecipeIds() {
        return HIDDEN_RECIPE_IDS;
    }

    public static boolean usesVirtualItem(Recipe<?> recipe) {
        if (recipe == null) {
            return false;
        }
        ItemStack output = recipe.getOutput();
        if (VirtualItemMapping.isVirtual(output)) {
            return true;
        }
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient == null || ingredient.isEmpty()) {
                continue;
            }
            for (ItemStack stack : ingredient.getMatchingStacks()) {
                if (VirtualItemMapping.isVirtual(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isHiddenRecipeId(Identifier id) {
        return HIDDEN_RECIPE_IDS.contains(id);
    }
}
