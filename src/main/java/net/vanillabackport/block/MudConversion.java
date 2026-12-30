package net.vanillabackport.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/**
 * Shared predicates and effects for the water-bottle -> mud conversion
 * (player interaction and dispenser).
 */
public final class MudConversion {
    private MudConversion() {
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack != null && stack.isOf(Items.POTION) && PotionUtil.getPotion(stack) == Potions.WATER;
    }

    public static boolean isConvertible(BlockState state) {
        return state.isOf(Blocks.DIRT) || state.isOf(Blocks.COARSE_DIRT) || state.isOf(Blocks.ROOTED_DIRT);
    }

    public static boolean isConvertibleTarget(ServerWorld world, BlockPos pos) {
        return isConvertible(world.getBlockState(pos));
    }

    public static void spawnSplashParticles(ServerWorld world, BlockPos pos) {
        for (int i = 0; i < 5; i++) {
            world.spawnParticles(
                    ParticleTypes.SPLASH,
                    pos.getX() + world.random.nextDouble(),
                    pos.getY() + 1.0,
                    pos.getZ() + world.random.nextDouble(),
                    1,
                    0.0, 0.0, 0.0, 1.0
            );
        }
    }

    public static void playConversionSounds(net.minecraft.world.World world, BlockPos pos, boolean includeSplash) {
        if (includeSplash) {
            world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
        world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!world.isClient) {
            world.emitGameEvent(null, net.minecraft.world.event.GameEvent.FLUID_PLACE, pos);
        }
    }
}
