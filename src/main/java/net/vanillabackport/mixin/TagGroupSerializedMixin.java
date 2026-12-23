package net.vanillabackport.mixin;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.tag.TagGroup;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(TagGroup.Serialized.class)
public interface TagGroupSerializedMixin {
    @Accessor("contents")
    Map<Identifier, IntList> vanillaBackport$getContents();

    @Invoker("<init>")
    static TagGroup.Serialized vanillaBackport$create(Map<Identifier, IntList> contents) {
        throw new AssertionError();
    }
}
