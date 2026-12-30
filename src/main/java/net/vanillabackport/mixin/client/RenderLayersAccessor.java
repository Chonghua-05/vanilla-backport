package net.vanillabackport.mixin.client;

import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(RenderLayers.class)
public interface RenderLayersAccessor {
    @Accessor("BLOCKS")
    static Map<Block, RenderLayer> vanillaBackport$getBlocks() {
        throw new AssertionError();
    }
}
