package net.vanillabackport.client;

import net.fabricmc.api.ClientModInitializer;
import net.vanillabackport.VanillaBackport;

/**
 * Optional client entrypoint. The handshake response itself is installed by a
 * client-only mixin; resources (blockstates/models/textures/lang) are loaded
 * from this mod jar automatically by Fabric Loader.
 */
public final class VanillaBackportClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VanillaBackport.LOGGER.info("Vanilla Backport client module loaded");
    }
}
