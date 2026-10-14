package net.nikenmar.compactf3plus;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import org.lwjgl.glfw.GLFW;

/**
 * The loader-agnostic core every platform entry point forwards to. Platforms own only
 * registration and hook wiring; everything the mod does happens behind these methods.
 */
public final class CompactF3Plus {
    public static final String MOD_ID = "compactf3plus";

    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
            "key.compactf3plus.toggleHud",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "key.categories.compactf3plus");

    private static long sessionStartMillis = System.currentTimeMillis();
    private static Platform platform;

    /** Called once from the platform entry point while the game starts. */
    public static void init(Platform platform) {
        CompactF3Plus.platform = platform;
        sessionStartMillis = System.currentTimeMillis();
    }

    public static Platform platform() {
        return platform;
    }

    /** The "Session" line counts from game start. */
    public static long sessionStartMillis() {
        return sessionStartMillis;
    }

    /**
     * End of every client tick. The toggle key is drained here rather than in a render
     * hook, so a press is handled even on frames where the HUD pass does not run (F1).
     */
    public static void onClientTick() {
        while (TOGGLE_HUD.consumeClick())
            F3Takeover.toggleFromKey();
    }

    /** Before any HUD layer, every frame. */
    public static void onHudPre(Minecraft mc) {
        FrameStats.onFrame(mc);
        F3Takeover.onHudPre(mc);
    }

    /**
     * Raw key events, after vanilla handled them. Only F3+1/2/3 matter: those chart
     * combos force the debug flag on, and must not read as an F3 press.
     */
    public static void onKeyInput(int key, int action) {
        if (action == GLFW.GLFW_RELEASE || key < GLFW.GLFW_KEY_1 || key > GLFW.GLFW_KEY_3)
            return;
        if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_F3))
            F3Takeover.onChartKey();
    }

    public static void onLogin(Connection connection) {
        F3Takeover.onLogin();
        ServerTpsEstimator.attach(connection);
    }

    private CompactF3Plus() {
    }
}
