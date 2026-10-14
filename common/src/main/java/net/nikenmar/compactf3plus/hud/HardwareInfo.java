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
    // hybrid-graphics laptops. NVIDIA appends bus and instruction-set noise after a slash
    // ("RTX 3070/PCIe/SSE2"); nothing after it names the card.
    static String gpuName() {
        if (gpuName == null) {
            String renderer = GlUtil.getRenderer();
            if (renderer == null || renderer.isBlank()) {
                gpuName = "Unknown";
            } else {
                int slash = renderer.indexOf('/');
                gpuName = (slash > 0 ? renderer.substring(0, slash) : renderer).trim();
            }
        }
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
