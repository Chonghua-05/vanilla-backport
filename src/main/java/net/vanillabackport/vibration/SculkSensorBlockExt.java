package net.vanillabackport.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Duck interface on {@link net.minecraft.block.SculkSensorBlock} exposing
 * 1.20.1 activation duration and resonance-aware activation.
 */
public interface SculkSensorBlockExt {
    int vanillaBackport$getActiveTicks();

    void vanillaBackport$activate(@Nullable Entity sourceEntity, World world, BlockPos pos,
                                  BlockState state, int power, int frequency);
}
