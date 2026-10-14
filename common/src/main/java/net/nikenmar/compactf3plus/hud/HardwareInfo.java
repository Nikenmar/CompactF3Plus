package net.nikenmar.compactf3plus.hud;

import com.mojang.blaze3d.platform.GlUtil;

/**
 * GPU and CPU names. Hardware does not change mid-session, so each is read once, on the
 * render thread (glGetString needs the GL context), and kept.
 */
final class HardwareInfo {
    private static String gpuName;
    private static String cpuName;

    // GL_RENDERER is the adapter actually driving the game, the useful part on
    // hybrid-graphics laptops. Drivers append bus, driver and kernel details; GpuNames
    // keeps only the card's name.
    static String gpuName() {
        if (gpuName == null)
            gpuName = GpuNames.clean(GlUtil.getRenderer());
        return gpuName;
    }

    // Same string vanilla F3 shows: "<threads>x <model>".
    static String cpuName() {
        if (cpuName == null)
            cpuName = GlUtil.getCpuInfo().trim();
        return cpuName;
    }

    private HardwareInfo() {
    }
}
