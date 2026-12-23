package net.vanillabackport.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.vanillabackport.block.MudConversion;
import net.vanillabackport.block.VanillaBackportBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds PotionItem.useOnBlock-equivalent behaviour (added in 1.19 vanilla) for
 * water bottles used on dirt, coarse dirt and rooted dirt.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$useWaterBottleOnDirt(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!MudConversion.isWaterBottle(stack)) {
            return;
        }
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState clickedState = world.getBlockState(pos);
        if (!MudConversion.isConvertible(clickedState)) {
            return;
        }

        PlayerEntity player = context.getPlayer();
        // Respect survival/adventure/spectator permissions, spawn protection and world border,
        // exactly like a normal block placement would. This injection runs at HEAD, before
        // vanilla ItemStack.useOnBlock checks allowModifyWorld, so the checks must be explicit.
        if (player != null) {
            if (player.isSpectator() || !player.getAbilities().allowModifyWorld) {
                return;
            }
            if (!world.canPlayerModifyAt(player, pos)) {
                return;
            }
        }
        // Splash sound first, then exchange the bottle, then particles + empty bottle sound,
        // mirroring modern vanilla's ordering closely enough for client prediction.
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (player != null) {
            ItemStack remainder = ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
            player.setStackInHand(context.getHand(), remainder);
            player.incrementStat(Stats.USED.getOrCreateStat(Items.POTION));
        }
        if (!world.isClient && world instanceof ServerWorld) {
            MudConversion.spawnSplashParticles((ServerWorld) world, pos);
        }
        MudConversion.playConversionSounds(world, pos, false);
        world.setBlockState(pos, VanillaBackportBlocks.MUD.getDefaultState());
        cir.setReturnValue(ActionResult.success(world.isClient));
    }
}
