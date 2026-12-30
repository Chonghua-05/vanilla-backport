package net.vanillabackport.vibration;

/**
 * Duck interface on {@link net.minecraft.block.entity.SculkSensorBlockEntity}
 * exposing 1.20.1 {@link VibrationSystem} components and subclass factory hooks.
 */
public interface SculkSensorBlockEntityExt extends VibrationSystem {
    VibrationSystem.Listener vanillaBackport$getVibrationListener();

    VibrationSystem.User vanillaBackport$createVibrationUser();

    void vanillaBackport$setLastVibrationFrequency(int frequency);
}
