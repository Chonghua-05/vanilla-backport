package net.vanillabackport.mixin;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.SynchronizeRecipesS2CPacket;
import net.minecraft.recipe.Recipe;
import net.vanillabackport.network.RecipeFilter;
import net.vanillabackport.virtual.PacketWriteContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(SynchronizeRecipesS2CPacket.class)
public abstract class SynchronizeRecipesS2CPacketMixin {
    @Shadow
    @Final
    private List<Recipe<?>> recipes;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeFiltered(PacketByteBuf buf, CallbackInfo ci) {
        if (!PacketWriteContext.isVanillaClient()) {
            return;
        }
        List<Recipe<?>> filtered = new ArrayList<>(this.recipes.size());
        for (Recipe<?> recipe : this.recipes) {
            if (RecipeFilter.usesVirtualItem(recipe)) {
                RecipeFilter.getHiddenRecipeIds().add(recipe.getId());
            } else {
                filtered.add(recipe);
            }
        }
        buf.writeVarInt(filtered.size());
        for (Recipe<?> recipe : filtered) {
            writeRecipeUnchecked(buf, recipe);
        }
        ci.cancel();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void writeRecipeUnchecked(PacketByteBuf buf, Recipe<?> recipe) {
        SynchronizeRecipesS2CPacket.writeRecipe(buf, (Recipe) recipe);
    }
}
