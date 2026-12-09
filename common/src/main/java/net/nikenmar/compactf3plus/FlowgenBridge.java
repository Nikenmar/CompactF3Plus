package net.nikenmar.compactf3plus;

import java.lang.reflect.Method;

/**
 * Reads Flowgen's public status by reflection, so this mod keeps working — and the line
 * simply does not exist — when Flowgen is not installed.
 * <p>
 * Flowgen exposes {@code com.nikenmar.flowgen.api.FlowgenStatus}, a class of static reads
 * with no Minecraft types in its signature, exactly so that a reader does not have to link
 * against it. Before it was renamed, the same mod was LSFGMine, with the same reads on
 * {@code com.nknmr.lsfgmine.api.LsfgStatus}; that class is still read when Flowgen is absent.
 * <p>
 * The methods are looked up once and cached; a lookup that fails is treated as "not
 * installed or a version we do not understand" and never retried, which keeps a broken
 * install from paying for reflection on every frame.
 */
public final class FlowgenBridge {
    private static final String FLOWGEN_API = "com.nikenmar.flowgen.api.FlowgenStatus";
    private static final String LSFGMINE_API = "com.nknmr.lsfgmine.api.LsfgStatus";

    private static boolean searched;
    private static Method shownPerSecond;
    private static Method isGenerating;
    // Flowgen after 1.0.0-rc.1 only; null on rc.1 and on LSFGMine.
    private static Method backend;
    // The label when there is no backend() to ask.
    private static String fixedLabel;

    /**
     * One reading of the other mod's status.
     *
     * @param label           the line's name for the backend making the frames: MCFG for
     *                        MCFlow, LSFG for Lossless Scaling, FG when it cannot be told
     * @param framesPerSecond frames the mod actually presented over its last second,
     *                        zero when it is presenting nothing
     * @param generating      whether the interpolation is producing frames beyond the
     *                        ones the game drew
     */
    public record Reading(String label, int framesPerSecond, boolean generating) {
    }

    /**
     * The current status, or null when neither mod is present or its API is unreadable.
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
            String label = backend != null ? label((String) backend.invoke(null)) : fixedLabel;
            return new Reading(label, (Integer) shownPerSecond.invoke(null), (Boolean) isGenerating.invoke(null));
        } catch (Exception e) {
            shownPerSecond = null;
            isGenerating = null;
            backend = null;
            return null;
        }
    }

    /**
     * Whether Flowgen (or LSFGMine) is present with a readable status API. The settings
     * screen uses this to hide the Flowgen toggle, which does nothing without it.
     */
    public static boolean isInstalled() {
        if (!searched) {
            searched = true;
            // Flowgen 1.0.0-rc.1 has no backend(), so it can only be labelled FG; LSFGMine
            // was always shown as LSFG.
            if (!bind(FLOWGEN_API, "FG")) {
                bind(LSFGMINE_API, "LSFG");
            }
        }
        return shownPerSecond != null && isGenerating != null;
    }

    /** The line's label for a {@code FlowgenStatus.backend()} id. */
    static String label(String backendId) {
        if ("mcflow".equals(backendId)) {
            return "MCFG";
        }
        if ("lsfg".equals(backendId)) {
            return "LSFG";
        }
        // No backend running, or one added after this was written.
        return "FG";
    }

    private static boolean bind(String apiClass, String label) {
        try {
            Class<?> api = Class.forName(apiClass);
            Method shown = api.getMethod("shownFramesPerSecond");
            Method generating = api.getMethod("isGenerating");
            Method backendMethod;
            try {
                backendMethod = api.getMethod("backend");
            } catch (NoSuchMethodException e) {
                backendMethod = null;
            }
            shownPerSecond = shown;
            isGenerating = generating;
            backend = backendMethod;
            fixedLabel = label;
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            // Not installed, or installed at a version without this API. Stay quiet.
            return false;
        } catch (LinkageError e) {
            // Present but unwilling to load. Same answer: stay quiet.
            return false;
        }
    }

    private FlowgenBridge() {
    }
}
