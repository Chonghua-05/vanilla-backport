package net.vanillabackport.mixin.vibration;

import net.minecraft.block.NoteBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Emits 1.20.1 {@code minecraft:note_block_play} (freq 10) whenever a note
 * block plays a note.
 */
@Mixin(NoteBlock.class)
public abstract class NoteBlockVibrationMixin {
    @Inject(
            method = "playNote",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/World;addSyncedBlockEvent(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/Block;II)V",
                    shift = At.Shift.AFTER
            )
    )
    private void vanillaBackport$emitNoteBlockPlay(World world, BlockPos pos, CallbackInfo ci) {
        if (!world.isClient) {
            ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                    VanillaBackportGameEvents.NOTE_BLOCK_PLAY,
                    pos,
                    GameEventContext.EMPTY
            );
        }
    }
}
