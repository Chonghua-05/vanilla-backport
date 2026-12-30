package net.vanillabackport.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.math.BlockPos;
import net.vanillabackport.vibration.SculkSensorBlockEntityExt;
import net.vanillabackport.vibration.SculkSensorVibrationUser;
import net.vanillabackport.vibration.VibrationSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Upgrades {@link SculkSensorBlockEntity} to store 1.20.1
 * {@link VibrationSystem.Data}, {@link VibrationSystem.User}, and
 * {@link VibrationSystem.Listener} with full 1.20.1 NBT persistence.
 */
@Mixin(SculkSensorBlockEntity.class)
public abstract class SculkSensorBlockEntityMixin extends BlockEntity implements SculkSensorBlockEntityExt {
    @Shadow
    private int lastVibrationFrequency;

    @Unique
    private VibrationSystem.Data vanillaBackport$vibrationData;
    @Unique
    private VibrationSystem.User vanillaBackport$vibrationUser;
    @Unique
    private VibrationSystem.Listener vanillaBackport$vibrationListener;

    protected SculkSensorBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * In 1.17.1 the constructor unconditionally casts {@code state.getBlock()} to
     * {@link SculkSensorBlock}. Guard that legacy cast so a chunk reload with a
     * swapped block state (e.g. sound suppressor) never throws ClassCastException.
     */
    @Redirect(
            method = "<init>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockState;getBlock()Lnet/minecraft/block/Block;")
    )
    private Block vanillaBackport$safeLegacyRangeLookup(BlockState state) {
        Block block = state.getBlock();
        return block instanceof SculkSensorBlock ? block : Blocks.SCULK_SENSOR;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vanillaBackport$initVibrationSystem(BlockPos pos, BlockState state, CallbackInfo ci) {
        this.vanillaBackport$vibrationUser = this.vanillaBackport$createVibrationUser();
        this.vanillaBackport$vibrationData = new VibrationSystem.Data();
        this.vanillaBackport$vibrationListener = new VibrationSystem.Listener(this);
    }

    @Override
    public VibrationSystem.User vanillaBackport$createVibrationUser() {
        return new SculkSensorVibrationUser((SculkSensorBlockEntity) (Object) this, this.pos);
    }

    @Override
    public VibrationSystem.Data getVibrationData() {
        return this.vanillaBackport$vibrationData;
    }

    @Override
    public VibrationSystem.User getVibrationUser() {
        return this.vanillaBackport$vibrationUser;
    }

    @Override
    public VibrationSystem.Listener vanillaBackport$getVibrationListener() {
        return this.vanillaBackport$vibrationListener;
    }

    @Override
    public void vanillaBackport$setLastVibrationFrequency(int frequency) {
        this.lastVibrationFrequency = frequency;
    }

    @Inject(method = "readNbt", at = @At("TAIL"))
    private void vanillaBackport$readVibrationData(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains(VibrationSystem.Data.NBT_KEY, NbtElement.COMPOUND_TYPE)) {
            this.vanillaBackport$vibrationData = VibrationSystem.Data.fromNbt(
                    nbt.getCompound(VibrationSystem.Data.NBT_KEY)
            );
        }
    }

    @Inject(method = "writeNbt", at = @At("TAIL"))
    private void vanillaBackport$writeVibrationData(NbtCompound nbt, CallbackInfoReturnable<NbtCompound> cir) {
        if (this.vanillaBackport$vibrationData != null) {
            nbt.put(VibrationSystem.Data.NBT_KEY, this.vanillaBackport$vibrationData.writeNbt());
        }
    }
}
