package net.vanillabackport.vibration;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

import java.util.Optional;

/**
 * 1.20-equivalent {@code VibrationSelector}.
 *
 * <p>Within the same server tick, picks the vibration with the smallest
 * distance, breaking distance ties by highest game-event frequency.
 * Candidates from later ticks never overwrite an already buffered candidate
 * from an earlier tick; {@link #chooseCandidate(long)} returns the buffered
 * candidate once the server clock has advanced strictly past its arrival tick.
 */
public final class VibrationSelector {
    private VibrationInfo candidate;
    private long candidateTick = -1L;

    public VibrationSelector() {
    }

    public VibrationSelector(Optional<VibrationInfo> candidate, long tick) {
        if (candidate.isPresent()) {
            this.candidate = candidate.get();
            this.candidateTick = tick;
        }
    }

    public void addCandidate(VibrationInfo vibration, long tick) {
        if (this.shouldReplaceVibration(vibration, tick)) {
            this.candidate = vibration;
            this.candidateTick = tick;
        }
    }

    private boolean shouldReplaceVibration(VibrationInfo vibration, long tick) {
        if (this.candidate == null) {
            return true;
        }
        if (tick != this.candidateTick) {
            return false;
        }
        if (vibration.distance() < this.candidate.distance()) {
            return true;
        }
        if (vibration.distance() > this.candidate.distance()) {
            return false;
        }
        return VibrationSystem.getGameEventFrequency(vibration.gameEvent())
                > VibrationSystem.getGameEventFrequency(this.candidate.gameEvent());
    }

    public Optional<VibrationInfo> chooseCandidate(long currentTick) {
        if (this.candidate == null) {
            return Optional.empty();
        }
        if (this.candidateTick < currentTick) {
            return Optional.of(this.candidate);
        }
        return Optional.empty();
    }

    public void clear() {
        this.candidate = null;
        this.candidateTick = -1L;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        if (this.candidate != null) {
            nbt.put("event", this.candidate.writeNbt());
            nbt.putLong("tick", this.candidateTick);
        } else {
            nbt.putLong("tick", -1L);
        }
        return nbt;
    }

    public static VibrationSelector fromNbt(NbtCompound nbt) {
        if (nbt == null) {
            return new VibrationSelector();
        }
        long tick = nbt.contains("tick", NbtElement.LONG_TYPE) ? nbt.getLong("tick") : -1L;
        if (nbt.contains("event", NbtElement.COMPOUND_TYPE)) {
            VibrationInfo info = VibrationInfo.fromNbt(nbt.getCompound("event"));
            if (info != null) {
                return new VibrationSelector(Optional.of(info), tick);
            }
        }
        return new VibrationSelector();
    }
}
