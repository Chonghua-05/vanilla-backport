package net.vanillabackport.dispenser;

import net.minecraft.block.Blocks;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.DispenserBehavior;
import net.minecraft.block.dispenser.ItemDispenserBehavior;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPointer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.vanillabackport.block.MudConversion;

/**
 * Registered for {@code Items.POTION}. A water bottle aimed at dirt, coarse dirt
 * or rooted dirt converts the target into mud and leaves an empty glass bottle in
 * the dispenser. Every other case falls back to vanilla item dispensing (the same
 * behaviour modern vanilla has for regular potions).
 */
public class WaterBottleDispenserBehavior implements DispenserBehavior {
    private final ItemDispenserBehavior fallback = new ItemDispenserBehavior();

    @Override
    public ItemStack dispense(BlockPointer pointer, ItemStack stack) {
        if (!MudConversion.isWaterBottle(stack)) {
            return this.fallback.dispense(pointer, stack);
        }

        ServerWorld world = pointer.getWorld();
        BlockPos dispenserPos = pointer.getPos();
        Direction facing = pointer.getBlockState().get(DispenserBlock.FACING);
        BlockPos targetPos = dispenserPos.offset(facing);

        if (!MudConversion.isConvertibleTarget(world, targetPos)) {
            return this.fallback.dispense(pointer, stack);
        }

        // Dispenser click, bottle empty and splash effects, plus particles (all vanilla ids).
        world.syncWorldEvent(1000, dispenserPos, 0);
        MudConversion.spawnSplashParticles(world, dispenserPos);
        MudConversion.playConversionSounds(world, dispenserPos, true);
        world.setBlockState(targetPos, net.vanillabackport.block.VanillaBackportBlocks.MUD.getDefaultState(), 3);

        ItemStack glassBottle = new ItemStack(Items.GLASS_BOTTLE);
        if (stack.getCount() <= 1) {
            return glassBottle;
        }

        // Potions normally stack to 1, but stay safe if a command created a larger stack.
        stack.decrement(1);
        DispenserBlockEntity blockEntity = pointer.getBlockEntity();
        if (blockEntity != null) {
            for (int slot = 0; slot < blockEntity.size(); slot++) {
                ItemStack existing = blockEntity.getStack(slot);
                if (existing.isEmpty()) {
                    blockEntity.setStack(slot, glassBottle);
                    return stack;
                }
                if (ItemStack.canCombine(existing, glassBottle) && existing.getCount() < existing.getMaxCount()) {
                    existing.increment(1);
                    return stack;
                }
            }
        }
        ItemDispenserBehavior.spawnItem(world, glassBottle, 6, facing, DispenserBlock.getOutputLocation(pointer));
        return stack;
    }
}
