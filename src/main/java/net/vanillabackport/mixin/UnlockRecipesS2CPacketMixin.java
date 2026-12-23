package net.vanillabackport.mixin;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.UnlockRecipesS2CPacket;
import net.minecraft.recipe.book.RecipeBookOptions;
import net.minecraft.util.Identifier;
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

/**
 * Keeps custom recipe ids out of the recipe book updates sent to non-mod
 * clients (they would reference recipes that were filtered out of
 * SynchronizeRecipesS2CPacket).
 */
@Mixin(UnlockRecipesS2CPacket.class)
public abstract class UnlockRecipesS2CPacketMixin {
    @Shadow
    @Final
    private UnlockRecipesS2CPacket.Action action;
    @Shadow
    @Final
    private List<Identifier> recipeIdsToChange;
    @Shadow
    @Final
    private List<Identifier> recipeIdsToInit;
    @Shadow
    @Final
    private RecipeBookOptions options;

    @Inject(method = "write", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$writeFiltered(PacketByteBuf buf, CallbackInfo ci) {
        if (!PacketWriteContext.isVanillaClient()) {
            return;
        }
        List<Identifier> change = filter(this.recipeIdsToChange);
        List<Identifier> init = filter(this.recipeIdsToInit);
        buf.writeEnumConstant(this.action);
        this.options.toPacket(buf);
        buf.writeCollection(change, (byteBuf, id) -> byteBuf.writeIdentifier(id));
        if (this.action == UnlockRecipesS2CPacket.Action.INIT) {
            buf.writeCollection(init, (byteBuf, id) -> byteBuf.writeIdentifier(id));
        }
        ci.cancel();
    }

    private static List<Identifier> filter(List<Identifier> ids) {
        List<Identifier> result = new ArrayList<>(ids.size());
        for (Identifier id : ids) {
            if (!RecipeFilter.isHiddenRecipeId(id)) {
                result.add(id);
            }
        }
        return result;
    }
}
