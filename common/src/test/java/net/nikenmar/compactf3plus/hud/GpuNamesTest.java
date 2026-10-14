package net.nikenmar.compactf3plus.hud;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GpuNamesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            # Mesa radeonsi, current format: "%s (radeonsi, %s%s%s, DRM %i.%i%s)"
            AMD Radeon RX 6700 XT (radeonsi, navi22, ACO, DRM 3.57, 6.10.5-arch1-1)                | AMD Radeon RX 6700 XT
            AMD Radeon Graphics (radeonsi, gfx1103_r1, LLVM 16.0.6, DRM 3.54, 6.5.7-300.fc39.x86_64) | AMD Radeon Graphics
            AMD Radeon (TM) R9 Fury Series (radeonsi, fiji, LLVM 15.0.7, DRM 3.54, 6.5.0)            | AMD Radeon R9 Fury Series
            AMD Radeon(TM) Vega 8 Graphics (radeonsi, renoir, ACO, DRM 3.57, 6.10.5)                 | AMD Radeon Vega 8 Graphics
            # Older Gallium format, with a slash inside the parentheses
            Gallium 0.4 on AMD BARTS (DRM 2.50.0 / 4.14.1, LLVM 3.9.1)                               | Gallium 0.4 on AMD BARTS
            # Mesa iris / crocus: "Mesa %s"
            Mesa Intel(R) UHD Graphics 620 (KBL GT2)                                                 | Intel UHD Graphics 620
            Mesa Intel(R) Arc(tm) A770 Graphics (DG2)                                                | Intel Arc A770 Graphics
            # Layered drivers
            zink Vulkan 1.3(AMD Radeon RX 6700 XT (RADV NAVI22) (MESA_RADV))                        | AMD Radeon RX 6700 XT
            zink Vulkan 1.3(NVIDIA GeForce RTX 3070 (NVIDIA_PROPRIETARY))                           | NVIDIA GeForce RTX 3070
            D3D12 (NVIDIA GeForce RTX 4070 SUPER)                                                    | NVIDIA GeForce RTX 4070 SUPER
            virgl (AMD Radeon RX 6700 XT (radeonsi, navi22, ACO, DRM 3.57, 6.10.5))                  | AMD Radeon RX 6700 XT
            # NVIDIA proprietary, Windows and Linux
            NVIDIA GeForce RTX 4070 SUPER/PCIe/SSE2                                                  | NVIDIA GeForce RTX 4070 SUPER
            Quadro P2000/PCIe/SSE2                                                                   | Quadro P2000
            # Windows AMD / Intel, Apple, software, nouveau
            AMD Radeon RX 6700 XT                                                                    | AMD Radeon RX 6700 XT
            Intel(R) UHD Graphics 620                                                                | Intel UHD Graphics 620
            Intel(R) Iris(R) Xe Graphics                                                             | Intel Iris Xe Graphics
            Apple M1                                                                                 | Apple M1
            llvmpipe (LLVM 17.0.6, 256 bits)                                                         | llvmpipe
            NV134                                                                                    | NV134
            # Nothing left after cleaning: the full string
            (weird)                                                                                  | (weird)
            """)
    void keepsOnlyTheCardsName(String renderer, String expected) {
        assertEquals(expected, GpuNames.clean(renderer));
    }

    @Test
    void missingRendererIsUnknown() {
        assertEquals("Unknown", GpuNames.clean(null));
        assertEquals("Unknown", GpuNames.clean("   "));
    }

    @Test
    void unknownLongFormatsAreCapped() {
        String name = GpuNames.clean("Some Very Long Unknown Renderer Name That Nobody Has Seen Before v2");
        assertEquals("Some Very Long Unknown Renderer Name Th…", name);
        assertEquals(GpuNames.MAX_LENGTH, name.length());
    }
}
