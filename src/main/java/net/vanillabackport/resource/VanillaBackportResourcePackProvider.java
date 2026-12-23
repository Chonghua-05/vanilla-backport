package net.vanillabackport.resource;

import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourcePackProvider;
import net.minecraft.resource.ResourcePackSource;

import java.util.function.Consumer;

/**
 * Registers the mod's resource/data pack as an always-enabled built-in pack.
 */
public final class VanillaBackportResourcePackProvider implements ResourcePackProvider {
    public static final VanillaBackportResourcePackProvider INSTANCE = new VanillaBackportResourcePackProvider();
    public static final String PROFILE_NAME = "vanilla_backport_resources";

    private VanillaBackportResourcePackProvider() {
    }

    @Override
    public void register(Consumer<ResourcePackProfile> consumer, ResourcePackProfile.Factory factory) {
        ResourcePackProfile profile = ResourcePackProfile.of(
                PROFILE_NAME,
                true,
                VanillaBackportResourcePack::new,
                factory,
                ResourcePackProfile.InsertionPosition.TOP,
                ResourcePackSource.PACK_SOURCE_BUILTIN
        );
        if (profile != null) {
            consumer.accept(profile);
        }
    }
}
