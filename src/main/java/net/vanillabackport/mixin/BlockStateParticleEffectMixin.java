package net.vanillabackport.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.util.collection.IdList;
import net.vanillabackport.virtual.PacketWriteContext;
import net.vanillabackport.virtual.VirtualBlockMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockStateParticleEffect.class)
public abstract class BlockStateParticleEffectMixin {
    @Redirect(
            method = "write",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/collection/IdList;getRawId(Ljava/lang/Object;)I")
    )
    private int vanillaBackport$mapParticleState(IdList<BlockState> idList, Object state) {
        BlockState actual = (BlockState) state;
        if (PacketWriteContext.isVanillaClient()) {
            actual = VirtualBlockMapping.getClientBlockState(actual);
        }
        return idList.getRawId(actual);
    }
}
