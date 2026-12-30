package net.vanillabackport.block.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.vanillabackport.block.CalibratedSculkSensorBlock;
import net.vanillabackport.mixin.BlockEntityAccessor;
import net.vanillabackport.vibration.GameEventContext;
import net.vanillabackport.vibration.SculkSensorBlockEntityExt;
import net.vanillabackport.vibration.SculkSensorVibrationUser;
import net.vanillabackport.vibration.VibrationSystem;

/**
 * Exact 1.20.1 {@code CalibratedSculkSensorBlockEntity} implementation.
 *
 * <p>Listener range is 16 blocks. Calibration filtering reads the redstone
 * power entering the amethyst input face ({@code FACING.getOpposite()}) via
 * {@code state.get(CalibratedSculkSensorBlock.FACING)} FIRST, filters by
 * frequency when {@code backSignal != 0}, and ONLY then calls
 * {@code super.canAcceptVibration} (which reads {@code SCULK_SENSOR_PHASE}).
 * Preserving this exact unguarded evaluation order keeps vanilla 1.20 IAE
 * sound suppressors 100% functional.
 */
public class CalibratedSculkSensorBlockEntity extends SculkSensorBlockEntity {
    public CalibratedSculkSensorBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        ((BlockEntityAccessor) this).vanillaBackport$setType(VanillaBackportBlockEntities.CALIBRATED_SCULK_SENSOR);
    }

    public VibrationSystem.User vanillaBackport$createVibrationUser() {
        return new CalibratedVibrationUser(this, this.pos);
    }

    public static void tick(World world, BlockPos pos, BlockState state, CalibratedSculkSensorBlockEntity blockEntity) {
        SculkSensorBlockEntityExt ext = (SculkSensorBlockEntityExt) blockEntity;
        VibrationSystem.Ticker.tick(world, ext.getVibrationData(), ext.getVibrationUser());
    }

    public static class CalibratedVibrationUser extends SculkSensorVibrationUser {
        public static final int LISTENER_RANGE = 16;

        public CalibratedVibrationUser(CalibratedSculkSensorBlockEntity blockEntity, BlockPos pos) {
            super(blockEntity, pos);
        }

        @Override
        public int getRange() {
            return LISTENER_RANGE;
        }

        @Override
        public boolean canAcceptVibration(ServerWorld world, BlockPos sourcePos, GameEvent event, GameEventContext context) {
            int backSignal = this.getBackSignal(world, this.pos, this.blockEntity.getCachedState());
            if (backSignal != 0 && VibrationSystem.getGameEventFrequency(event) != backSignal) {
                return false;
            }
            return super.canAcceptVibration(world, sourcePos, event, context);
        }

        private int getBackSignal(World world, BlockPos pos, BlockState state) {
            Direction direction = state.get(CalibratedSculkSensorBlock.FACING).getOpposite();
            return world.getEmittedRedstonePower(pos.offset(direction), direction);
        }
    }
}
