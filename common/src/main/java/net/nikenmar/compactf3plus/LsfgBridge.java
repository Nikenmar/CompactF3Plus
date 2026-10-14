package net.nikenmar.compactf3plus;

import java.lang.reflect.Method;

/**
 * Reads LSFGMine's public status by reflection, so this mod keeps working — and the line
 * simply does not exist — when LSFGMine is not installed.
 * <p>
 * LSFGMine exposes {@code com.nknmr.lsfgmine.api.LsfgStatus}, a class of static reads with
 * no Minecraft types in its signature, exactly so that a reader does not have to link
 * against it. The methods are looked up once and cached; a lookup that fails is treated as
 * "not installed or a version we do not understand" and never retried, which keeps a broken
 * install from paying for reflection on every frame.
 */
public final class LsfgBridge {
    private static boolean searched;
    private static Method shownPerSecond;
    private static Method isGenerating;

    /**
     * One reading of the other mod's status.
     *
     * @param framesPerSecond frames LSFGMine actually presented over its last second,
     *                        zero when it is presenting nothing
     * @param generating      whether the interpolation is producing frames beyond the
     *                        ones the game drew
     */
    public record Reading(int framesPerSecond, boolean generating) {
    }

    /**
     * The current status, or null when LSFGMine is absent or its API unreadable.
     * <p>
     * An invocation that throws drops the cached methods for good rather than throwing
     * every frame: a mid-session version swap is not a thing that happens, and a method
     * that fails once will fail forever.
     */
    public static Reading read() {
        if (!isInstalled()) {
            return null;
        }
        try {
            return new Reading((Integer) shownPerSecond.invoke(null), (Boolean) isGenerating.invoke(null));
        } catch (Exception e) {
            shownPerSecond = null;
            isGenerating = null;
            return null;
        }
    }

    /**
     * Whether LSFGMine is present with a readable status API. The settings screen uses
     * this to hide the LSFG toggle, which does nothing without it.
     */
    public static boolean isInstalled() {
        if (!searched) {
            searched = true;
            try {
                Class<?> api = Class.forName("com.nknmr.lsfgmine.api.LsfgStatus");
                shownPerSecond = api.getMethod("shownFramesPerSecond");
                isGenerating = api.getMethod("isGenerating");
            } catch (ClassNotFoundException | NoSuchMethodException e) {
                // Not installed, or installed at a version without this API. Stay quiet.
            } catch (LinkageError e) {
                // Present but unwilling to load. Same answer: stay quiet.
            }
        }
        return shownPerSecond != null && isGenerating != null;
    }

    private LsfgBridge() {
    }
}
