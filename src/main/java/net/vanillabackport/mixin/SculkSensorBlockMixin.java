package net.vanillabackport.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import net.minecraft.block.enums.SculkSensorPhase;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.listener.GameEventListener;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.SculkSensorBlockEntityExt;
import net.vanillabackport.vibration.SculkSensorBlockExt;
import net.vanillabackport.vibration.VanillaBackportGameEvents;
import net.vanillabackport.vibration.VanillaBackportTags;
import net.vanillabackport.vibration.VibrationSystem;
import net.vanillabackport.vibration.WorldGameEventExt;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * Upgrades vanilla {@link SculkSensorBlock} to exact 1.20.1 mechanics:
 * <ul>
 *   <li>Replaces {@link SculkSensorBlock#FREQUENCIES} with the 1.20.1 table;</li>
 *   <li>30gt active + 10gt cooldown (40gt total; calibrated overrides active to 10gt);</li>
 *   <li>Plays {@code CLICKING_STOP} at the end of cooldown (when returning to {@code INACTIVE});</li>
 *   <li>Downward strong redstone power ({@code direction == Direction.UP});</li>
 *   <li>Stepping on top schedules {@code STEP} via {@code forceScheduleVibration};</li>
 *   <li>Amethyst block resonance across all 6 adjacent faces with exact 1.20.1 musical pitch table.</li>
 * </ul>
 */
@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorBlockMixin extends BlockWithEntity implements SculkSensorBlockExt {
    @Mutable
    @Shadow
    @Final
    public static Object2IntMap<GameEvent> FREQUENCIES;

    @Shadow
    @Final
    public static EnumProperty<SculkSensorPhase> SCULK_SENSOR_PHASE;

    @Shadow
    @Final
    public static IntProperty POWER;

    @Shadow
    @Final
    public static BooleanProperty WATERLOGGED;

    @Unique
    private static final int VANILLA_BACKPORT$COOLDOWN_TICKS = 10;

    @Unique
    private static final float[] VANILLA_BACKPORT$RESONANCE_PITCH = Util.make(new float[16], pitches -> {
        int[] notes = new int[]{0, 0, 2, 4, 6, 7, 9, 10, 12, 14, 15, 18, 19, 21, 22, 24};
        for (int i = 0; i < 16; i++) {
            pitches[i] = (float) Math.pow(2.0, (double) (notes[i] - 12) / 12.0);
        }
    });

    protected SculkSensorBlockMixin(Settings settings) {
        super(settings);
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vanillaBackport$replaceFrequencies(CallbackInfo ci) {
        FREQUENCIES = VibrationSystem.FREQUENCIES;
    }

    @Override
    public int vanillaBackport$getActiveTicks() {
        return 30;
    }

    @Override
    public void vanillaBackport$activate(@Nullable Entity sourceEntity, World world, BlockPos pos,
                                         BlockState state, int power, int frequency) {
        world.setBlockState(pos, state.with(SCULK_SENSOR_PHASE, SculkSensorPhase.ACTIVE).with(POWER, power), Block.NOTIFY_ALL);
        world.getBlockTickScheduler().schedule(pos, state.getBlock(), this.vanillaBackport$getActiveTicks());
        vanillaBackport$updateNeighbors(world, pos, state);
        if (frequency >= 1 && frequency <= 15) {
            vanillaBackport$tryResonateVibration(sourceEntity, world, pos, frequency);
        }
        ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                VanillaBackportGameEvents.SCULK_SENSOR_TENDRILS_CLICKING,
                pos,
                GameEventContext.of(sourceEntity)
        );
        if (!state.get(WATERLOGGED)) {
            world.playSound(
                    null,
                    (double) pos.getX() + 0.5,
                    (double) pos.getY() + 0.5,
                    (double) pos.getZ() + 0.5,
                    SoundEvents.BLOCK_SCULK_SENSOR_CLICKING,
                    SoundCategory.BLOCKS,
                    1.0F,
                    world.random.nextFloat() * 0.2F + 0.8F
            );
        }
    }

    @Unique
    private static void vanillaBackport$tryResonateVibration(@Nullable Entity sourceEntity, World world,
                                                             BlockPos pos, int frequency) {
        for (Direction dir : Direction.values()) {
            BlockPos adjacentPos = pos.offset(dir);
            BlockState adjacentState = world.getBlockState(adjacentPos);
            if (VanillaBackportTags.isVibrationResonator(adjacentState)) {
                ((WorldGameEventExt) world).vanillaBackport$emitGameEvent(
                        VibrationSystem.getResonanceEventByFrequency(frequency),
                        adjacentPos,
                        GameEventContext.of(sourceEntity, adjacentState)
                );
                float pitch = VANILLA_BACKPORT$RESONANCE_PITCH[frequency];
                // Use vanilla 1.17.1 BLOCK_AMETHYST_BLOCK_CHIME with 1.20.1 resonance pitch so
                // zero custom SoundEvent ids are ever registered or leaked to vanilla/Via clients.
                world.playSound(null, adjacentPos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0F, pitch);
            }
        }
    }

    @Unique
    private static void vanillaBackport$updateNeighbors(World world, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        world.updateNeighborsAlways(pos, block);
        world.updateNeighborsAlways(pos.down(), block);
    }

    @Inject(method = "scheduledTick", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$scheduledTick120(BlockState state, ServerWorld world, BlockPos pos, Random random,
                                                  CallbackInfo ci) {
        if (SculkSensorBlock.getPhase(state) != SculkSensorPhase.ACTIVE) {
            if (SculkSensorBlock.getPhase(state) == SculkSensorPhase.COOLDOWN) {
                world.setBlockState(pos, state.with(SCULK_SENSOR_PHASE, SculkSensorPhase.INACTIVE), Block.NOTIFY_ALL);
                if (!state.get(WATERLOGGED)) {
                    world.playSound(
                            null,
                            pos,
                            SoundEvents.BLOCK_SCULK_SENSOR_CLICKING_STOP,
                            SoundCategory.BLOCKS,
                            1.0F,
                            world.random.nextFloat() * 0.2F + 0.8F
                    );
                }
            }
            ci.cancel();
            return;
        }
        SculkSensorBlock.setCooldown(world, pos, state);
        ci.cancel();
    }

    @Inject(method = "setCooldown", at = @At("HEAD"), cancellable = true)
    private static void vanillaBackport$setCooldown120(World world, BlockPos pos, BlockState state, CallbackInfo ci) {
        world.setBlockState(pos, state.with(SCULK_SENSOR_PHASE, SculkSensorPhase.COOLDOWN).with(POWER, 0), Block.NOTIFY_ALL);
        world.getBlockTickScheduler().schedule(pos, state.getBlock(), VANILLA_BACKPORT$COOLDOWN_TICKS);
        vanillaBackport$updateNeighbors(world, pos, state);
        ci.cancel();
    }

    @Inject(method = "setActive", at = @At("HEAD"), cancellable = true)
    private static void vanillaBackport$redirectLegacySetActive(World world, BlockPos pos, BlockState state, int power,
                                                                CallbackInfo ci) {
        if (state.getBlock() instanceof SculkSensorBlockExt) {
            ((SculkSensorBlockExt) state.getBlock()).vanillaBackport$activate(null, world, pos, state, power, 0);
            ci.cancel();
        }
    }

    @Inject(method = "onBlockAdded", at = @At("HEAD"), cancellable = true)
    private void vanillaBackport$onBlockAdded120(BlockState state, World world, BlockPos pos,
                                                 BlockState oldState, boolean notify, CallbackInfo ci) {
        if (!world.isClient && !state.isOf(oldState.getBlock())) {
            if (state.get(POWER) > 0 && !world.getBlockTickScheduler().isScheduled(pos, this)) {
                world.setBlockState(pos, state.with(POWER, 0), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }
        ci.cancel();
    }

    @Redirect(
            method = "onStateReplaced",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/block/SculkSensorBlock;updateNeighbors(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)V")
    )
    private void vanillaBackport$updateNeighborsOnReplace(World world, BlockPos pos,
                                                          BlockState state, World w, BlockPos p, BlockState newState, boolean moved) {
        vanillaBackport$updateNeighbors(world, pos, state);
    }

    @Inject(method = "getGameEventListener", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void vanillaBackport$getVibrationListener(World world, T blockEntity,
                                                                              CallbackInfoReturnable<GameEventListener> cir) {
        if (blockEntity instanceof SculkSensorBlockEntityExt) {
            cir.setReturnValue(((SculkSensorBlockEntityExt) blockEntity).vanillaBackport$getVibrationListener());
        }
    }

    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void vanillaBackport$getTicker120(World world, BlockState state,
                                                                      BlockEntityType<T> type,
                                                                      CallbackInfoReturnable<BlockEntityTicker<T>> cir) {
        if (!world.isClient) {
            cir.setReturnValue(checkType(type, BlockEntityType.SCULK_SENSOR, (w, p, s, be) -> {
                SculkSensorBlockEntityExt ext = (SculkSensorBlockEntityExt) be;
                VibrationSystem.Ticker.tick(w, ext.getVibrationData(), ext.getVibrationUser());
            }));
        } else {
            cir.setReturnValue(null);
        }
    }

    @Override
    public int getStrongRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return direction == Direction.UP ? state.getWeakRedstonePower(world, pos, direction) : 0;
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (!world.isClient && SculkSensorBlock.isInactive(state) && world instanceof ServerWorld) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof SculkSensorBlockEntityExt) {
                SculkSensorBlockEntityExt ext = (SculkSensorBlockEntityExt) be;
                ServerWorld serverWorld = (ServerWorld) world;
                if (ext.getVibrationUser().canAcceptVibration(serverWorld, pos, GameEvent.STEP, GameEventContext.of(state))) {
                    ext.vanillaBackport$getVibrationListener().forceScheduleVibration(
                            serverWorld,
                            GameEvent.STEP,
                            GameEventContext.of(entity),
                            entity.getPos()
                    );
                }
            }
        }
        super.onSteppedOn(world, pos, state, entity);
    }
}
