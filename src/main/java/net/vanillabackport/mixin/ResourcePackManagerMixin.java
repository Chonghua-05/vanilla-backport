package net.vanillabackport.mixin;

import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProvider;
import net.vanillabackport.resource.VanillaBackportResourcePackProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Arrays;

/**
 * Injects our self-contained resource/data pack provider into every
 * ResourcePackManager (dedicated server data packs, client resources and
 * integrated server data packs) without requiring Fabric API's resource loader.
 */
@Mixin(ResourcePackManager.class)
public abstract class ResourcePackManagerMixin {
    @ModifyVariable(
            method = "<init>(Lnet/minecraft/resource/ResourcePackProfile$Factory;[Lnet/minecraft/resource/ResourcePackProvider;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private static ResourcePackProvider[] vanillaBackport$addResourceProvider(ResourcePackProvider[] providers) {
        ResourcePackProvider[] source = providers == null ? new ResourcePackProvider[0] : providers;
        for (ResourcePackProvider provider : source) {
            if (provider instanceof VanillaBackportResourcePackProvider) {
                return source;
            }
        }
        ResourcePackProvider[] extended = Arrays.copyOf(source, source.length + 1);
        extended[source.length] = VanillaBackportResourcePackProvider.INSTANCE;
        return extended;
    }
}
