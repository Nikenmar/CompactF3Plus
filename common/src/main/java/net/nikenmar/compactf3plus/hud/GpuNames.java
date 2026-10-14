package net.nikenmar.compactf3plus.hud;

/**
 * Turns the OpenGL renderer string into just the card's name. Drivers pack more into it,
 * and on Linux most of it is noise for a compact HUD:
 * <ul>
 * <li>Mesa radeonsi: {@code AMD Radeon RX 6700 XT (radeonsi, navi22, ACO, DRM 3.57, <kernel>)}</li>
 * <li>Mesa iris: {@code Mesa Intel(R) UHD Graphics 620 (KBL GT2)}</li>
 * <li>zink: {@code zink Vulkan 1.3(AMD Radeon RX 6700 XT (RADV NAVI22) (MESA_RADV))}, and
 * the other layered drivers, d3d12 and virgl</li>
 * <li>NVIDIA: {@code NVIDIA GeForce RTX 3070/PCIe/SSE2}</li>
 * <li>llvmpipe: {@code llvmpipe (LLVM 17.0.6, 256 bits)}</li>
 * </ul>
 * The format is not guaranteed by anyone, so every step only removes a known kind of noise,
 * an empty result falls back to the full string, and the length is capped for the formats
 * nobody has seen yet. Vanilla F3 still shows the full string.
 */
final class GpuNames {
    static final int MAX_LENGTH = 40;

    static String clean(String renderer) {
        if (renderer == null || renderer.isBlank())
            return "Unknown";
        String raw = renderer.trim();

        // Trademark marks first: some AMD names are "AMD Radeon (TM) R9 Fury Series", and
        // cutting at the first parenthesis below would leave only "AMD Radeon".
        String name = raw.replace("(R)", "").replace("(r)", "")
                .replace("(TM)", "").replace("(tm)", "")
                .replace("®", "").replace("™", "");

        // Layered drivers wrap the real device's name: zink (GL on Vulkan) as
        // "zink Vulkan 1.3(<device> (<driver>))", d3d12 (WSL) as "D3D12 (<adapter>)",
        // virgl (VMs) as "virgl (<host renderer>)". Unwrap, then clean what is inside.
        if (name.startsWith("zink ") || name.startsWith("D3D12 ") || name.startsWith("virgl ")) {
            int open = name.indexOf('(');
            int close = name.lastIndexOf(')');
            if (open >= 0 && close > open)
                name = name.substring(open + 1, close);
        }
        // NVIDIA's "/PCIe/SSE2" tail.
        int slash = name.indexOf('/');
        if (slash > 0)
            name = name.substring(0, slash);
        // Mesa's driver details: "(radeonsi, ...)", "(KBL GT2)", "(RADV NAVI22)", "(LLVM ...)".
        int paren = name.indexOf('(');
        if (paren > 0)
            name = name.substring(0, paren);
        if (name.startsWith("Mesa "))
            name = name.substring("Mesa ".length());

        name = name.trim().replaceAll("\\s+", " ");
        if (name.isEmpty())
            name = raw;
        if (name.length() > MAX_LENGTH)
            name = name.substring(0, MAX_LENGTH - 1).trim() + "…";
        return name;
    }

    private GpuNames() {
    }
}
