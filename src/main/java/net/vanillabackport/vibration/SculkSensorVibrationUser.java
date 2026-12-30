package net.vanillabackport.vibration;

import net.minecraft.block.BlockState;
import net.minecraft.block.SculkSensorBlock;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.event.BlockPositionSource;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import org.jetbrains.annotations.Nullable;

/**
 * Exact 1.20.1 {@code SculkSensorBlockEntity.VibrationUser} implementation.
 *
 * <p>Intentionally calls {@link SculkSensorBlock#isInactive(BlockState)}
 * directly on {@code blockEntity.getCachedState()} without guarding property
 * presence so vanilla 1.20 IAE sound suppressors behave identically.
 */
public class SculkSensorVibrationUser implements VibrationSystem.User {
    public static final int LISTENER_RANGE = 8;

    protected final SculkSensorBlockEntity blockEntity;
    protected final BlockPos pos;
    private final PositionSource positionSource;

    public SculkSensorVibrationUser(SculkSensorBlockEntity blockEntity, BlockPos pos) {
        this.blockEntity = blockEntity;
        this.pos = pos;
        this.positionSource = new BlockPositionSource(pos);
    }

    @Override
    public int getRange() {
        return LISTENER_RANGE;
    }

    @Override
    public PositionSource getPositionSource() {
        return this.positionSource;
    }

    @Override
    public boolean triggersAvoidVibration() {
        return true;
    }

    @Override
    public boolean requiresAdjacentChunksTicking() {
        return true;
    }

    @Override
    public boolean canAcceptVibration(ServerWorld world, BlockPos sourcePos, GameEvent event, GameEventContext context) {
        if (sourcePos.equals(this.pos) && (event == GameEvent.BLOCK_DESTROY || event == GameEvent.BLOCK_PLACE)) {
            return false;
        }
        return SculkSensorBlock.isInactive(this.blockEntity.getCachedState());
    }

    @Override
    public void accept(ServerWorld world, BlockPos sourcePos, GameEvent event,
                       @Nullable Entity sourceEntity, @Nullable Entity projectileOwner, float distance) {
        BlockState state = this.blockEntity.getCachedState();
        if (SculkSensorBlock.isInactive(state)) {
            int frequency = VibrationSystem.getGameEventFrequency(event);
            ((SculkSensorBlockEntityExt) this.blockEntity).vanillaBackport$setLastVibrationFrequency(frequency);
            int power = VibrationSystem.getRedstoneStrengthForDistance(distance, this.getRange());
            if (state.getBlock() instanceof SculkSensorBlock) {
                ((SculkSensorBlockExt) state.getBlock()).vanillaBackport$activate(
                        sourceEntity, world, this.pos, state, power, frequency
                );
            }
        }
    }

    @Override
    public void onDataChanged() {
        this.blockEntity.markDirty();
    }
}
