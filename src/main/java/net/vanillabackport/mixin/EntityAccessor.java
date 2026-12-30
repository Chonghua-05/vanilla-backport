package net.vanillabackport.mixin;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicInteger;

@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("CURRENT_ID")
    static AtomicInteger vanillaBackport$getCurrentId() {
        throw new AssertionError();
    }
}
