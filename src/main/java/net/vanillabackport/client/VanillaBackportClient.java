package net.vanillabackport.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.render.RenderLayer;
import net.vanillabackport.VanillaBackport;
import net.vanillabackport.block.VanillaBackportBlocks;
import net.vanillabackport.mixin.client.RenderLayersAccessor;

/**
 * Optional client entrypoint. The handshake response itself is installed by a
 * client-only mixin; resources (blockstates/models/textures/lang) are loaded
 * from this mod jar automatically by Fabric Loader.
 */
public final class VanillaBackportClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RenderLayersAccessor.vanillaBackport$getBlocks().put(
                VanillaBackportBlocks.CALIBRATED_SCULK_SENSOR,
                RenderLayer.getCutout()
        );
        VanillaBackport.LOGGER.info("Vanilla Backport client module loaded");
    }
}
