package net.nikenmar.compactf3plus.hud;

import net.nikenmar.compactf3plus.compat.Compat;

/**
 * GPU and CPU names. Hardware does not change mid-session, so each is read once, on the
 * render thread (the GPU device lives there), and kept.
 */
final class HardwareInfo {
    private static String gpuName;
    private static String cpuName;

    // The adapter actually driving the game, the useful part on hybrid-graphics laptops.
    // Drivers append bus, driver and kernel details; GpuNames keeps only the card's name.
    static String gpuName() {
        if (gpuName == null)
            gpuName = GpuNames.clean(Compat.get().gpuRenderer());
        return gpuName;
    }

    // Same string vanilla F3 shows: "<threads>x <model>".
    static String cpuName() {
        if (cpuName == null)
            cpuName = Compat.get().cpuInfo().trim();
        return cpuName;
    }

    private HardwareInfo() {
    }
}
