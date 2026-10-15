package net.nikenmar.compactf3plus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.nikenmar.compactf3plus.config.HudOptions;

/**
 * Lets F3 open and close the compact HUD instead of the vanilla debug screen, and shows
 * the 3D axis gizmo while the vanilla screen is hidden. Loader-agnostic: the hooks are
 * the mixins in {@code net.nikenmar.compactf3plus.mixin}, which both loaders apply.
 * <p>
 * In 26.x the vanilla screen is {@code Minecraft#debugEntries}' overlay flag. A plain F3
 * press reaches it only through {@link DebugScreenEntryList#toggleDebugOverlay()} (called
 * from the keyboard handler alone), which the mixin turns into a toggle of the compact HUD
 * while replaceF3 is on. The F3+1/2/3/4 charts switch the flag on directly, so they never
 * read as an F3 press; their flag is cleared again before the debug screen draws.
 * <p>
 * The gizmo is vanilla's own 3D crosshair, drawn while the THREE_DIMENSIONAL_CROSSHAIR
 * entry is enabled. The mixin answers "enabled" for it while the gizmo is wanted instead
 * of changing the entry's status, which vanilla saves to disk: the player's own setting
 * for that entry is never touched.
 */
public final class F3Takeover {
    private static boolean compactHudEnabled = false;
    // True when the current HUD session was opened by F3. F8 and enabledByDefault leave
    // it false, so they never bring up the gizmo.
    private static boolean compactHudOpenedViaF3 = false;

    public static boolean isHudEnabled() {
        return compactHudEnabled;
    }

    /** The toggle key (F8): opens the HUD in plain mode, never with the gizmo. */
    public static void toggleFromKey() {
        compactHudEnabled = !compactHudEnabled;
        compactHudOpenedViaF3 = false;
    }

    public static void onLogin() {
        compactHudEnabled = HudOptions.enabledByDefault.get();
        compactHudOpenedViaF3 = false;
    }

    /**
     * A plain F3 press, before vanilla toggles its screen. Returns true when the press was
     * taken over and vanilla must not see it.
     */
    public static boolean onF3Pressed() {
        if (!HudOptions.replaceF3.get())
            return false;
        compactHudEnabled = !compactHudEnabled;
        // True if F3 just opened the HUD; false if F3 just closed it.
        compactHudOpenedViaF3 = compactHudEnabled;
        return true;
    }

    /** Before the HUD, every frame: the vanilla screen stays shut while replaceF3 is on. */
    public static void onHudPre(Minecraft mc) {
        if (HudOptions.replaceF3.get() && mc.debugEntries.isOverlayVisible())
            mc.debugEntries.setOverlayVisible(false);
    }

    /** Whether vanilla's 3D crosshair should draw as the gizmo right now. */
    public static boolean wantGizmo() {
        return HudOptions.replaceF3.get() && HudOptions.showGizmo.get() && compactHudEnabled
                && compactHudOpenedViaF3;
    }

    /** Whether the compact HUD draws this frame. */
    public static boolean shouldDrawHud(Minecraft mc) {
        if (HudOptions.replaceF3.get())
            return compactHudEnabled;
        // replaceF3 off: never stack on top of a real F3 screen.
        return compactHudEnabled && !mc.debugEntries.isOverlayVisible();
    }

    private F3Takeover() {
    }
}
