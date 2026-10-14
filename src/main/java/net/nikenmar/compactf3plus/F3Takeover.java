package net.nikenmar.compactf3plus;

import net.minecraft.client.Minecraft;
import net.nikenmar.compactf3plus.config.HudOptions;

/**
 * Lets F3 open and close the compact HUD instead of the vanilla debug screen, and keeps
 * the 3D axis gizmo available while the vanilla screen is hidden. Loader-agnostic: each
 * platform only forwards its render hooks here.
 * <p>
 * In 1.21.1 the vanilla screen is governed by {@code DebugScreenOverlay#renderDebug}.
 * The pre-HUD hook reads that flag as "the player pressed F3" and immediately CLEARS it,
 * rather than suppressing the debug layer: every mod that politely hides its own HUD while
 * F3 is open (minimaps, Jade, ...) asks the same flag, and a cleared flag stops telling
 * them F3 is open when it is not.
 */
public final class F3Takeover {
    private static boolean compactHudEnabled = false;
    // True when the current HUD session was opened by F3. F8 and enabledByDefault leave
    // it false, so they never bring up the gizmo.
    private static boolean compactHudOpenedViaF3 = false;
    // Only ever true while replaceF3 is OFF, where it mirrors the real flag. It exists so
    // that turning replaceF3 on while vanilla F3 is already open is not read as a press.
    private static boolean wasDebugShowing = false;
    // Set while the flag is switched on for the crosshair layer only (see beforeLayer).
    private static boolean toggledForCrosshair = false;
    // F3+1, F3+2 and F3+3 (profiler, FPS and network charts) force renderDebug true with
    // no plain F3 press behind it. Vanilla only toggles the overlay on F3 *release* and
    // skips that toggle after a combo, so a combo never carries an F3 toggle of its own.
    private static boolean debugFlagFromChartKey = false;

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
        wasDebugShowing = false;
    }

    /** A chart combo (F3+1/2/3) has just been handled by vanilla and set the flag. */
    public static void onChartKey() {
        debugFlagFromChartKey = true;
    }

    /** Before any HUD layer draws, every frame. */
    public static void onHudPre(Minecraft mc) {
        // Ahead of the replaceF3 check on purpose: a gizmo toggle that leaked out of the
        // previous frame must be undone even if the setting was switched off since.
        // Left standing, the leftover flag reads as an F3 press below.
        restoreGizmoToggle(mc);

        // Consumed here either way: the chart key's flag is about to be read below, or
        // the flag is already clear and the marker is stale. Only F1 defers it, because
        // showDebugScreen() reads false while hideGui is on and the flag would otherwise
        // surface later as an unexplained F3 press.
        boolean flagFromChartKey = debugFlagFromChartKey;
        if (!mc.options.hideGui)
            debugFlagFromChartKey = false;

        if (!HudOptions.replaceF3.get())
            return;

        boolean debugShowing = mc.getDebugOverlay().showDebugScreen();
        if (debugShowing != wasDebugShowing && !flagFromChartKey) {
            compactHudEnabled = !compactHudEnabled;
            // True if F3 just opened the HUD; false if F3 just closed it.
            compactHudOpenedViaF3 = compactHudEnabled;
        }
        if (debugShowing)
            mc.getDebugOverlay().toggleOverlay();
        wasDebugShowing = false;
    }

    /**
     * Before a HUD layer draws. The gizmo is drawn by the vanilla crosshair layer, gated
     * on the same flag cleared above, so it is switched back on for that one layer only.
     * Any other layer means the crosshair is behind us and the flag goes back off; that
     * matters because NeoForge fires a layer's Post only if its Pre was not cancelled, so
     * a mod cancelling the crosshair would otherwise leave the flag standing all the way
     * to the debug layer.
     */
    public static void beforeLayer(Minecraft mc, boolean crosshair) {
        if (!HudOptions.replaceF3.get())
            return;
        if (!crosshair) {
            restoreGizmoToggle(mc);
            return;
        }
        if (wantGizmo() && !mc.options.hideGui && !mc.getDebugOverlay().showDebugScreen()) {
            mc.getDebugOverlay().toggleOverlay();
            toggledForCrosshair = true;
        }
    }

    /** Right after the crosshair layer drew: the normal place the flag comes back off. */
    public static void afterCrosshair(Minecraft mc) {
        restoreGizmoToggle(mc);
    }

    /**
     * While replaceF3 is on, the vanilla debug screen must never reach the framebuffer,
     * whoever set the flag. The pre-hook already clears it, so this only bites when
     * something flipped it back mid-frame.
     */
    public static boolean shouldBlockVanillaDebugScreen() {
        return HudOptions.replaceF3.get();
    }

    /** Whether the compact HUD draws this frame. Called once per frame, after the layers. */
    public static boolean shouldDrawHud(Minecraft mc) {
        if (HudOptions.replaceF3.get())
            return compactHudEnabled;
        // replaceF3 off: never stack on top of a real F3 screen.
        boolean debugShowing = mc.getDebugOverlay().showDebugScreen();
        wasDebugShowing = debugShowing;
        return compactHudEnabled && !debugShowing;
    }

    private static boolean wantGizmo() {
        return HudOptions.showGizmo.get() && compactHudEnabled && compactHudOpenedViaF3;
    }

    // Exact inverse of the one toggleOverlay() done for the gizmo, paired through our own
    // boolean: showDebugScreen() folds in hideGui and would refuse to restore under F1.
    private static void restoreGizmoToggle(Minecraft mc) {
        if (toggledForCrosshair) {
            toggledForCrosshair = false;
            mc.getDebugOverlay().toggleOverlay();
        }
    }

    private F3Takeover() {
    }
}
