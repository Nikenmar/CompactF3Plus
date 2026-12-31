package net.nikenmar.compactf3plus;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.resources.Identifier;

import java.util.function.Function;

/**
 * The loader-agnostic core every platform entry point forwards to. Platforms own only
 * registration and hook wiring; everything the mod does happens behind these methods.
 */
public final class CompactF3Plus {
    public static final String MOD_ID = "compactf3plus";

    /** Id of the key category; each platform registers the category its own way. */
    public static final Identifier KEY_CATEGORY_ID = Identifier.fromNamespaceAndPath(MOD_ID, "main");

    private static KeyMapping toggleHud;
    private static Function<String, String> modNames;
    private static long sessionStartMillis = System.currentTimeMillis();

    /**
     * Called once from the platform entry point while the game starts, with the key
     * category the platform registered under {@link #KEY_CATEGORY_ID}.
     */
    public static void init(KeyMapping.Category keyCategory, Function<String, String> modNameLookup) {
        modNames = modNameLookup;
        sessionStartMillis = System.currentTimeMillis();
        // F8 by name, not by InputConstants.KEY_F8: the constant would be inlined at compile
        // time, and 26.3 renumbered the keys (SDL) while 26.1 and 26.2 use GLFW's numbers.
        toggleHud = new KeyMapping("key.compactf3plus.toggleHud",
                InputConstants.getKey("key.keyboard.f8").getValue(), keyCategory);
    }

    /** Loader display name for a biome or dimension namespace, or null for a datapack. */
    public static String modName(String namespace) {
        return modNames.apply(namespace);
    }

    /** The toggle key (F8 by default), for the platform to register. */
    public static KeyMapping toggleHudKey() {
        return toggleHud;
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
        while (toggleHud.consumeClick())
            F3Takeover.toggleFromKey();
    }

    /** Before the HUD, every frame. */
    public static void onHudPre(Minecraft mc) {
        FrameStats.onFrame(mc);
        F3Takeover.onHudPre(mc);
    }

    public static void onLogin(Connection connection) {
        F3Takeover.onLogin();
        ServerTpsEstimator.attach(connection);
    }

    private CompactF3Plus() {
    }
}
