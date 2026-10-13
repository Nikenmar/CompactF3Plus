package net.nikenmar.compactf3plus;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

@Mod("compactf3plus")
public class CompactF3Plus {
    public CompactF3Plus(IEventBus modBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, CompactF3PlusConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class,
                (container, parent) -> new CompactF3PlusConfigScreen(parent));
        modBus.addListener(HudRenderer::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onPreRenderGui);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onRenderGui);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onRenderGuiLayerPre);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onRenderGuiLayerPost);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onPlaySound);
        NeoForge.EVENT_BUS.addListener(HudRenderer::onKeyInput);
    }

    private static final class HudRenderer {
        private static boolean compactHudEnabled = false;
        // True when the active HUD session was opened by pressing F3. F8 and
        // enabledByDefault leave it false, so they never bring up the gizmo.
        private static boolean compactHudOpenedViaF3 = false;
        private static boolean wasDebugShowing = false;
        private static SoundInstance currentMusicInstance = null;
        private static String currentMusicTrackName = "";
        private static final int AVG_FPS_SECONDS = 60;
        private static final LinkedList<Integer> fpsHistory = new LinkedList<>();
        private static long lastFpsSampleTime = 0;

        private static final int STUTTER_HISTORY_SIZE = 600;
        private static final double[] frameTimesBuf = new double[STUTTER_HISTORY_SIZE];
        private static int frameTimeIdx = 0;
        private static int framesCollected = 0;
        private static long lastFrameTimeNano = System.nanoTime();

        // 1% low is refreshed a few times a second: it sorts the frame buffer, and a
        // number that changes every frame is unreadable anyway.
        private static final long ONE_PERCENT_LOW_INTERVAL_MS = 250;
        // Below this many frames "the slowest 1%" is a single frame or none.
        private static final int ONE_PERCENT_LOW_MIN_FRAMES = 100;
        private static final double[] frameTimesSorted = new double[STUTTER_HISTORY_SIZE];
        private static long lastOnePercentLowCalc = 0;
        private static int onePercentLowFps = 0;

        private static final long sessionStartTime = System.currentTimeMillis();

        // Hardware never changes mid-session, so both strings are read once, on the
        // render thread (glGetString needs the GL context), and kept.
        private static String gpuName = null;
        private static String cpuName = null;

        // Each candidate item costs a raycast, so the visible-items count is refreshed
        // a few times a second rather than every frame.
        private static final long DROPPED_ITEMS_SCAN_INTERVAL_MS = 250;
        private static long lastDroppedItemsScan = 0;
        private static int visibleDroppedStacks = 0;
        private static int visibleDroppedItems = 0;
        private static final KeyMapping TOGGLE_HUD = new KeyMapping(
                "key.compactf3plus.toggleHud",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F8,
                "key.categories.compactf3plus");

        // Reusable Object Pools
        private static final List<HudLine> lines = new ArrayList<>();
        private static int currentLineIndex = 0;

        private static class TextSegment {
            String text;
            int color;

            TextSegment(String text, int color) {
                this.text = text;
                this.color = color;
            }

            void set(String text, int color) {
                this.text = text;
                this.color = color;
            }
        }

        private static class HudLine {
            final List<TextSegment> segments = new ArrayList<>();
            int currentSegmentIndex = 0;

            void reset() {
                currentSegmentIndex = 0;
            }

            void addSegment(String text, int color) {
                if (currentSegmentIndex < segments.size()) {
                    segments.get(currentSegmentIndex).set(text, color);
                } else {
                    segments.add(new TextSegment(text, color));
                }
                currentSegmentIndex++;
            }

            void addSegment(String text) {
                addSegment(text, 0xFFFFFF);
            }
        }

        private static HudLine nextLine() {
            if (currentLineIndex < lines.size()) {
                HudLine line = lines.get(currentLineIndex);
                line.reset();
                currentLineIndex++;
                return line;
            } else {
                HudLine line = new HudLine();
                lines.add(line);
                currentLineIndex++;
                return line;
            }
        }

        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(TOGGLE_HUD);
        }

        private static String formatTrackName(String rawPath) {
            if (rawPath == null)
                return "Unknown";
            String[] parts = rawPath.split("[/.]");
            String fileName = parts[parts.length - 1];

            StringBuilder sb = new StringBuilder();
            for (String word : fileName.split("_")) {
                if (!word.isEmpty()) {
                    if (sb.length() > 0)
                        sb.append(' ');
                    sb.append(Character.toUpperCase(word.charAt(0)));
                    if (word.length() > 1)
                        sb.append(word.substring(1));
                }
            }
            return sb.toString();
        }

        public static void onPlaySound(PlaySoundEvent event) {
            SoundInstance sound = event.getSound();
            if (sound != null && (sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.RECORDS)) {
                currentMusicInstance = sound;
                currentMusicTrackName = "Unknown";
            }
        }

        // Frame rate of the slowest 1% of the frames in the stutter buffer, taken as the
        // 99th-percentile frame time. 0 while the buffer is too short to say.
        private static int onePercentLow() {
            long now = System.currentTimeMillis();
            if (now - lastOnePercentLowCalc < ONE_PERCENT_LOW_INTERVAL_MS)
                return onePercentLowFps;
            lastOnePercentLowCalc = now;

            // Until the ring buffer wraps, the valid frames are exactly 0..framesCollected.
            int n = framesCollected;
            if (n < ONE_PERCENT_LOW_MIN_FRAMES) {
                onePercentLowFps = 0;
                return 0;
            }
            System.arraycopy(frameTimesBuf, 0, frameTimesSorted, 0, n);
            Arrays.sort(frameTimesSorted, 0, n);
            double p99FrameMs = frameTimesSorted[(int) Math.ceil(n * 0.99) - 1];
            onePercentLowFps = (int) Math.round(1000.0 / p99FrameMs);
            return onePercentLowFps;
        }

        // GL_RENDERER is the adapter actually driving the game, which is the useful part
        // on hybrid-graphics laptops. NVIDIA appends bus/instruction-set noise after a
        // slash ("RTX 3070/PCIe/SSE2"); nothing after it names the card.
        private static String gpuName() {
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
        private static String cpuName() {
            if (cpuName == null) {
                cpuName = GlUtil.getCpuInfo().trim();
            }
            return cpuName;
        }

        // Counts only dropped items the player could see with their own eyes: inside
        // the view frustum, within entity render distance, and with a clear line from
        // the camera. Items the client knows about but that are off screen or behind
        // blocks are left out on purpose, so the line can never act as an item ESP.
        // VISUAL shapes let the ray through glass and other see-through blocks, and
        // fluids are ignored because you can see an item lying under water.
        private static void scanVisibleDroppedItems(Minecraft mc, LocalPlayer player) {
            long now = System.currentTimeMillis();
            if (now - lastDroppedItemsScan < DROPPED_ITEMS_SCAN_INTERVAL_MS)
                return;
            lastDroppedItemsScan = now;
            visibleDroppedStacks = 0;
            visibleDroppedItems = 0;

            ClientLevel level = mc.level;
            Frustum frustum = mc.levelRenderer.getFrustum();
            if (level == null || frustum == null)
                return;

            // The camera, not the player's eyes, so third-person view counts what is
            // actually on screen.
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            for (Entity entity : level.entitiesForRendering()) {
                if (!(entity instanceof ItemEntity item) || item.isRemoved())
                    continue;
                // Vanilla's own render check (distance + inflated frustum), then a
                // strict frustum test so items just past the screen edge stay out.
                if (!dispatcher.shouldRender(item, frustum, eye.x, eye.y, eye.z)
                        || !frustum.isVisible(item.getBoundingBox()))
                    continue;
                HitResult hit = level.clip(new ClipContext(eye, item.getBoundingBox().getCenter(),
                        ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
                if (hit.getType() != HitResult.Type.MISS)
                    continue;
                visibleDroppedStacks++;
                visibleDroppedItems += item.getItem().getCount();
            }
        }

        // Renders a generic "name=value" for any property without knowing its type.
        @SuppressWarnings({"unchecked", "rawtypes"})
        private static String propertyValueName(Property<?> property, Comparable<?> value) {
            return ((Property) property).getName((Comparable) value);
        }

        public static void onPlayerLogin(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
            compactHudEnabled = CompactF3PlusConfig.enabledByDefault.get();
            compactHudOpenedViaF3 = false;
            wasDebugShowing = false;
            ServerTpsEstimator.attach(event.getConnection());
        }

        private static boolean toggledForCrosshair = false;

        // F3+1, F3+2 and F3+3 (profiler, FPS and network charts) force renderDebug true
        // without anyone pressing plain F3, so to the state machine below they look
        // exactly like an F3 press and used to close the compact HUD. Vanilla only
        // toggles the overlay on F3 *release* and skips that toggle after a combo, so a
        // combo never produces a real F3 toggle of its own; marking it here lets the
        // pre-hook clear the flag without flipping the HUD.
        private static boolean debugFlagFromChartKey = false;

        // InputEvent.Key fires after KeyboardHandler has already handled the key, so by
        // now the chart toggle has run and the flag is set.
        public static void onKeyInput(InputEvent.Key event) {
            if (event.getAction() == GLFW.GLFW_RELEASE)
                return;
            int key = event.getKey();
            if (key < GLFW.GLFW_KEY_1 || key > GLFW.GLFW_KEY_3)
                return;
            if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_KEY_F3))
                debugFlagFromChartKey = true;
        }

        // Runs before the whole HUD pipeline. Detects the F3 toggle and then CLEARS
        // the vanilla debug flag, rather than cancelling the DEBUG_OVERLAY layer.
        //
        // Cancelling the layer used to leave showDebugScreen() == true for the entire
        // frame, so every other mod that politely hides its HUD while F3 is open
        // (Immersive Overlays, minimaps, Jade/TOP, ...) went blank whenever our
        // compact HUD was opened with F3. Gui guards the debug overlay behind that
        // same flag, so clearing it hides vanilla F3 just as effectively and stops
        // lying to everyone else. Matches what the 26.1 branch already does.
        public static void onPreRenderGui(RenderGuiEvent.Pre event) {
            // Deliberately ahead of the replaceF3 check: a gizmo toggle that leaked out
            // of the previous HUD pass has to be undone even if the setting was switched
            // off in between. Left standing, that leftover renderDebug=true reads as a
            // user F3 press below and closes the compact HUD on its own.
            restoreGizmoToggle();

            Minecraft mc = Minecraft.getInstance();

            // Consumed here whatever happens next: either the chart key's flag is about
            // to be read below, or the flag is already clear and the marker is stale.
            // Only F1 defers it, because showDebugScreen() reads false while hideGui is
            // on and the flag would otherwise surface later as an unexplained F3 press.
            boolean flagFromChartKey = debugFlagFromChartKey;
            if (!mc.options.hideGui)
                debugFlagFromChartKey = false;

            if (!CompactF3PlusConfig.replaceF3.get())
                return;

            // wasDebugShowing only ever holds true while replaceF3 is OFF, where
            // onRenderGui mirrors the real flag into it. With replaceF3 ON we consume
            // the flag every frame and reset it below, so this comparison reads as "the
            // flag is set"; the extra state exists so that switching replaceF3 on while
            // vanilla F3 is already open is not mistaken for a fresh F3 press.
            boolean debugShowing = mc.getDebugOverlay().showDebugScreen();
            if (debugShowing != wasDebugShowing && !flagFromChartKey) {
                compactHudEnabled = !compactHudEnabled;
                // True if F3 just opened the HUD; false if F3 just closed it.
                compactHudOpenedViaF3 = compactHudEnabled;
            }
            if (debugShowing) {
                mc.getDebugOverlay().toggleOverlay();
            }
            wasDebugShowing = false;
        }

        private static boolean wantGizmo() {
            return CompactF3PlusConfig.showGizmo.get()
                    && compactHudEnabled
                    && compactHudOpenedViaF3;
        }

        // The 3D gizmo is drawn by the vanilla CROSSHAIR layer, gated on the same
        // debug flag we just cleared. So switch it back on for the duration of that
        // one layer when the gizmo is wanted — the inverse of what this used to do.
        public static void onRenderGuiLayerPre(RenderGuiLayerEvent.Pre event) {
            if (!CompactF3PlusConfig.replaceF3.get())
                return;

            Minecraft mc = Minecraft.getInstance();
            boolean crosshair = event.getName().equals(VanillaGuiLayers.CROSSHAIR);

            // Any other layer means the crosshair is already behind us, so this is where
            // the temporary flag comes back off. Restoring here instead of relying only
            // on onRenderGuiLayerPost is the actual fix for the one-frame vanilla-F3
            // flash: GuiLayerManager fires Post ONLY when the matching Pre was not
            // cancelled, so any mod that cancels the crosshair layer used to leave
            // renderDebug=true standing all the way to DEBUG_OVERLAY, sixteen layers
            // later, which then painted the entire vanilla debug screen for that frame.
            if (!crosshair)
                restoreGizmoToggle();

            // Belt and braces: while replaceF3 is on, the vanilla F3 screen must never
            // reach the framebuffer, no matter who set the flag or when. onPreRenderGui
            // already clears it before any layer draws, so this only bites if something
            // flipped it back mid-pipeline.
            if (event.getName().equals(VanillaGuiLayers.DEBUG_OVERLAY)) {
                event.setCanceled(true);
                return;
            }

            if (crosshair
                    && wantGizmo()
                    && !mc.options.hideGui
                    && !mc.getDebugOverlay().showDebugScreen()) {
                mc.getDebugOverlay().toggleOverlay();
                toggledForCrosshair = true;
            }
        }

        public static void onRenderGuiLayerPost(RenderGuiLayerEvent.Post event) {
            // Normal path: restore right after the crosshair drew, so the flag is true
            // for exactly one layer. The guards above cover the cancelled case.
            if (event.getName().equals(VanillaGuiLayers.CROSSHAIR))
                restoreGizmoToggle();
        }

        // Exact inverse of the single toggleOverlay() done for the gizmo. Paired through
        // toggledForCrosshair rather than by reading showDebugScreen(), which would
        // refuse to restore while hideGui (F1) is on and leak the flag again.
        private static void restoreGizmoToggle() {
            if (toggledForCrosshair) {
                toggledForCrosshair = false;
                Minecraft.getInstance().getDebugOverlay().toggleOverlay();
            }
        }

        public static void onRenderGui(RenderGuiEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (TOGGLE_HUD.consumeClick()) {
                compactHudEnabled = !compactHudEnabled;
                // F8 opens the HUD in "plain" mode — never with the gizmo.
                compactHudOpenedViaF3 = false;
            }
            LocalPlayer player = mc.player;
            if (player == null || mc.options.hideGui)
                return;

            boolean debugShowing = mc.getDebugOverlay().showDebugScreen();
            if (CompactF3PlusConfig.replaceF3.get()) {
                // replaceF3=on: the state machine already ran in onPreRenderGui.
                if (!compactHudEnabled)
                    return;
            } else {
                wasDebugShowing = debugShowing;
                // replaceF3=off: don't stack our HUD on top of a real F3 screen.
                if (!compactHudEnabled || debugShowing)
                    return;
            }

            Font font = mc.font;
            boolean useColors = CompactF3PlusConfig.colorIndicators.get();
            currentLineIndex = 0;

            int fps = mc.getFps();
            long now2 = System.currentTimeMillis();
            if (now2 - lastFpsSampleTime >= 1000) {
                fpsHistory.add(fps);
                if (fpsHistory.size() > AVG_FPS_SECONDS)
                    fpsHistory.removeFirst();
                lastFpsSampleTime = now2;
            }
            int avgFps = 0;
            for (int f : fpsHistory)
                avgFps += f;
            avgFps = fpsHistory.isEmpty() ? fps : avgFps / fpsHistory.size();

            long nowNano = System.nanoTime();
            double frameDeltaMs = (nowNano - lastFrameTimeNano) / 1_000_000.0;
            lastFrameTimeNano = nowNano;
            if (frameDeltaMs > 0 && frameDeltaMs < 1000) {
                frameTimesBuf[frameTimeIdx] = frameDeltaMs;
                frameTimeIdx = (frameTimeIdx + 1) % STUTTER_HISTORY_SIZE;
                if (framesCollected < STUTTER_HISTORY_SIZE)
                    framesCollected++;
            }

            // FPS
            if (CompactF3PlusConfig.showFps.get()) {
                float msPerFrame = 1000f / fps;

                // We only need a minimum of say, 10 seconds of history to start calculating an
                // average effectively.
                // It will continue building up to AVG_FPS_SECONDS (60 seconds).
                int fpsColor = 0xFFFFFF;
                if (useColors) {
                    if (fpsHistory.size() >= 10 && avgFps > 0) {
                        float ratio = (float) fps / (float) avgFps;
                        // green if fps is at least 80% of average
                        if (ratio >= 0.80f) {
                            fpsColor = 0x55FF55;
                        }
                        // yellow if fps is between 50% and 80% of average
                        else if (ratio >= 0.50f) {
                            fpsColor = 0xFFFF55;
                        }
                        // red if fps is below 50% of average
                        else {
                            fpsColor = 0xFF5555;
                        }
                    } else {
                        // fallback while buffer is filling
                        if (fps > 60)
                            fpsColor = 0x55FF55;
                        else if (fps >= 30)
                            fpsColor = 0xFFFF55;
                        else
                            fpsColor = 0xFF5555;
                    }
                }

                HudLine line = nextLine();
                if (useColors) {
                    line.addSegment("FPS: ", 0xFFFFFF);
                    line.addSegment(String.valueOf(fps), fpsColor);
                    line.addSegment(" (" + avgFps + " avg) " + (Math.round(msPerFrame * 10) / 10.0) + " ms", 0xFFFFFF);
                } else {
                    line.addSegment(
                            "FPS: " + fps + " (" + avgFps + " avg) " + (Math.round(msPerFrame * 10) / 10.0) + " ms");
                }

                if (CompactF3PlusConfig.showOnePercentLow.get()) {
                    int low = onePercentLow();
                    if (low > 0)
                        line.addSegment(" | 1% low: " + low);
                }
            }

            // LSFG — what frame generation actually put on the screen, measured by LSFGMine
            // itself. The FPS line above counts rendered frames, which is only half the
            // story once a generator sits in the pipeline; and when replaceF3 is on,
            // LSFGMine's own decorated debug line is never drawn at all, because the
            // vanilla F3 screen it rewrites is the thing we suppress. Without LSFGMine
            // installed the read comes back null and the line does not exist, rather than
            // sitting there reading zero.
            if (CompactF3PlusConfig.showLsfg.get()) {
                LsfgBridge.Reading lsfg = LsfgBridge.read();
                if (lsfg != null && lsfg.framesPerSecond() > 0) {
                    String state = lsfg.generating() ? " (generating)" : " (passing)";
                    if (useColors) {
                        // Green while generated frames are actually arriving; yellow when
                        // the takeover is up but only passing the game's own frames
                        // through, which is where a generator that stopped working hides.
                        int lsfgColor = lsfg.generating() ? 0x55FF55 : 0xFFFF55;
                        HudLine line = nextLine();
                        line.addSegment("LSFG: ", 0xFFFFFF);
                        line.addSegment(String.valueOf(lsfg.framesPerSecond()), lsfgColor);
                        line.addSegment(" fps" + state, 0xFFFFFF);
                    } else {
                        nextLine().addSegment("LSFG: " + lsfg.framesPerSecond() + " fps" + state);
                    }
                }
            }

            // System (RAM / Lag / TPS)
            boolean showSys = CompactF3PlusConfig.showSystem.get();
            boolean showLag = CompactF3PlusConfig.showLag.get();
            boolean showTps = CompactF3PlusConfig.showTps.get();

            if (showSys || showLag || showTps) {
                List<TextSegment> sysSegs = new ArrayList<>();
                String sysStr = "";

                if (showSys) {
                    Runtime rt = Runtime.getRuntime();
                    long usedMB = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
                    long maxMB = rt.maxMemory() / 1024 / 1024;

                    sysSegs.add(new TextSegment("RAM: " + usedMB + "/" + maxMB + " MB", 0xFFFFFF));
                    sysStr += "RAM: " + usedMB + "/" + maxMB + " MB";
                }

                if (showLag) {
                    int stutters = 0;
                    int framesToCheck = Math.min(framesCollected, Math.max(10, avgFps));
                    if (framesToCheck > 0 && avgFps > 0) {
                        double expectedMs = 1000.0 / avgFps;
                        double stutterThreshold = Math.max(expectedMs * 2.0, 16.6); // at least 16.6ms to be a stutter
                        int startIdx = frameTimeIdx - framesToCheck;
                        if (startIdx < 0)
                            startIdx += STUTTER_HISTORY_SIZE;
                        for (int i = 0; i < framesToCheck; i++) {
                            int idx = (startIdx + i) % STUTTER_HISTORY_SIZE;
                            if (frameTimesBuf[idx] > stutterThreshold)
                                stutters++;
                        }
                    }
                    double stutterRate = framesToCheck > 0 ? (stutters / (double) framesToCheck) * 100.0 : 0;
                    String stutterVal = (Math.round(stutterRate * 10) / 10.0) + "%";
                    int stutterColor = 0x55FF55;
                    if (stutterRate >= 5.0)
                        stutterColor = 0xFFFF55;
                    if (stutterRate >= 10.0)
                        stutterColor = 0xFF5555;

                    if (!sysSegs.isEmpty()) {
                        sysSegs.add(new TextSegment(" | ", 0xFFFFFF));
                        sysStr += " | ";
                    }
                    sysSegs.add(new TextSegment("Lag: ", 0xFFFFFF));
                    sysSegs.add(new TextSegment(stutterVal, useColors ? stutterColor : 0xFFFFFF));
                    sysStr += "Lag: " + stutterVal;
                }

                if (showTps) {
                    // Singleplayer and LAN hosts read the real tick time from their own
                    // server. On a remote server that number does not exist client-side,
                    // so it is estimated from the server's time syncs and marked "~".
                    IntegratedServer server = mc.getSingleplayerServer();
                    double tps = Double.NaN;
                    String tpsLabel = "TPS: ";
                    if (server != null) {
                        double mspt = server.getAverageTickTimeNanos() / 1_000_000.0;
                        tps = Math.min(20.0, 1000.0 / mspt);
                    } else if (mc.level != null) {
                        // Jitter can push the estimate past the target rate; never past
                        // what the server is actually set to (/tick rate).
                        tps = Math.min(ServerTpsEstimator.estimate(), mc.level.tickRateManager().tickrate());
                        tpsLabel = "~TPS: ";
                    }
                    if (!Double.isNaN(tps)) {
                        int tpsColor = 0x55FF55;
                        if (tps < 19.0)
                            tpsColor = 0xFFFF55;
                        if (tps < 15.0)
                            tpsColor = 0xFF5555;

                        if (!sysSegs.isEmpty()) {
                            sysSegs.add(new TextSegment(" | ", 0xFFFFFF));
                            sysStr += " | ";
                        }
                        sysSegs.add(new TextSegment(tpsLabel, 0xFFFFFF));
                        sysSegs.add(new TextSegment(String.valueOf(Math.round(tps * 10) / 10.0),
                                useColors ? tpsColor : 0xFFFFFF));
                        sysStr += tpsLabel + (Math.round(tps * 10) / 10.0);
                    }
                }

                if (!sysSegs.isEmpty()) {
                    if (useColors) {
                        HudLine line = nextLine();
                        for (TextSegment seg : sysSegs) {
                            line.addSegment(seg.text, seg.color);
                        }
                    } else {
                        nextLine().addSegment(sysStr);
                    }
                }
            }

            // Hardware
            if (CompactF3PlusConfig.showGpu.get()) {
                nextLine().addSegment("GPU: " + gpuName());
            }
            if (CompactF3PlusConfig.showCpu.get()) {
                nextLine().addSegment("CPU: " + cpuName());
            }

            // Coordinates
            if (CompactF3PlusConfig.showCoords.get()) {
                nextLine().addSegment("XYZ: " + (Math.round(player.getX() * 10) / 10.0) + ", "
                        + (Math.round(player.getY() * 10) / 10.0) + ", "
                        + (Math.round(player.getZ() * 10) / 10.0));
            }

            // Portal math: the Nether is 1/8 scale horizontally (vanilla dimension
            // types; modded dimensions get no line). Block coordinates, because that
            // is what a portal is placed by.
            if (CompactF3PlusConfig.showNetherCoords.get()) {
                ResourceKey<Level> dimension = player.level().dimension();
                if (Level.OVERWORLD.equals(dimension)) {
                    nextLine().addSegment("Nether: " + Mth.floor(player.getX() / 8.0) + ", "
                            + Mth.floor(player.getZ() / 8.0));
                } else if (Level.NETHER.equals(dimension)) {
                    nextLine().addSegment("Overworld: " + Mth.floor(player.getX() * 8.0) + ", "
                            + Mth.floor(player.getZ() * 8.0));
                }
            }

            // Subchunk / Slime
            if (CompactF3PlusConfig.showSubchunk.get()) {
                BlockPos pos = player.blockPosition();
                int cx = pos.getX() >> 4;
                int cy = pos.getY() >> 4;
                int cz = pos.getZ() >> 4;
                String subchunkLine = "Chunk: " + cx + " " + cy + " " + cz + " | Subchunk: " + (pos.getX() & 15) + " "
                        + (pos.getY() & 15) + " " + (pos.getZ() & 15);

                IntegratedServer server = mc.getSingleplayerServer();
                if (server != null) {
                    try {
                        long seed = server.getWorldData().worldGenOptions().seed();
                        long l = seed + (long) (cx * cx * 4987142) + (long) (cx * 5947611) + (long) (cz * cz) * 4392871L
                                + (long) (cz * 389711) ^ 987234911L;
                        java.util.Random rnd = new java.util.Random(l);
                        boolean isSlime = rnd.nextInt(10) == 0;
                        subchunkLine += " | Slime Chunk: " + (isSlime ? "Yes" : "No");
                    } catch (Exception e) {
                        // Ignore
                    }
                }
                nextLine().addSegment(subchunkLine);
            }

            // Local Difficulty
            if (CompactF3PlusConfig.showLocalDifficulty.get()) {
                net.minecraft.world.DifficultyInstance diff = player.level()
                        .getCurrentDifficultyAt(player.blockPosition());
                float effective = diff.getEffectiveDifficulty();
                float special = diff.getSpecialMultiplier();
                nextLine().addSegment("Local Diff: " + (Math.round(effective * 100) / 100.0) + " | "
                        + (Math.round(special * 100) / 100.0));
            }

            // Entities
            if (CompactF3PlusConfig.showEntities.get()) {
                String debugEntities = mc.levelRenderer.getEntityStatistics();
                String eCount = debugEntities;
                int commaIdx = debugEntities.indexOf(',');
                if (commaIdx != -1) {
                    eCount = debugEntities.substring(0, commaIdx);
                }
                eCount = eCount.replace("E: ", "");
                nextLine().addSegment("Entities: " + eCount);
            }

            // Dropped items in sight — item total first, then how many entities
            // (stacks on the ground) they are split across.
            if (CompactF3PlusConfig.showDroppedItems.get()) {
                scanVisibleDroppedItems(mc, player);
                nextLine().addSegment("Dropped Items: " + visibleDroppedItems + " ("
                        + visibleDroppedStacks + (visibleDroppedStacks == 1 ? " stack)" : " stacks)"));
            }

            // Session + Ping
            boolean showSes = CompactF3PlusConfig.showSession.get();
            boolean showPing = CompactF3PlusConfig.showPing.get();
            if (showSes || showPing) {
                String sessionLine = "";
                if (showSes) {
                    long sessionMs = System.currentTimeMillis() - sessionStartTime;
                    long sessionSec = sessionMs / 1000;
                    long sH = sessionSec / 3600;
                    long sM = (sessionSec % 3600) / 60;
                    long sS = sessionSec % 60;
                    sessionLine += "Session: " + (sH < 10 ? "0" : "") + sH + ":" + (sM < 10 ? "0" : "") + sM + ":"
                            + (sS < 10 ? "0" : "") + sS;
                }

                if (showPing) {
                    PlayerInfo playerInfo = mc.getConnection() != null
                            ? mc.getConnection().getPlayerInfo(player.getUUID())
                            : null;
                    if (playerInfo != null && !mc.isLocalServer()) {
                        if (!sessionLine.isEmpty())
                            sessionLine += " | ";
                        sessionLine += "Ping: " + playerInfo.getLatency() + " ms";
                    }
                }

                if (!sessionLine.isEmpty()) {
                    nextLine().addSegment(sessionLine);
                }
            }

            // Speed
            if (CompactF3PlusConfig.showSpeed.get()) {
                Vec3 now = player.position();
                Vec3 prev = new Vec3(player.xo, player.yo, player.zo);
                double dx = now.x - prev.x;
                double dy = now.y - prev.y;
                double dz = now.z - prev.z;
                double speed = now.distanceTo(prev) * 20.0;
                double speedHorizontal = Math.sqrt(dx * dx + dz * dz) * 20.0;
                double speedVertical = dy * 20.0;

                if (CompactF3PlusConfig.detailedSpeed.get()) {
                    double speedKmh = speed * 3.6;
                    double speedKmhHorizontal = speedHorizontal * 3.6;
                    double speedKmhVertical = speedVertical * 3.6;

                    nextLine().addSegment("Speed:");
                    nextLine().addSegment(" - Horizontal: " + (Math.round(speedKmhHorizontal * 100) / 100.0) + " km/h ("
                            + (Math.round(speedHorizontal * 100) / 100.0) + " m/s)");
                    nextLine().addSegment(" - Vertical: " + (Math.round(speedKmhVertical * 100) / 100.0) + " km/h ("
                            + (Math.round(speedVertical * 100) / 100.0) + " m/s)");
                    nextLine().addSegment(" - Total Speed: " + (Math.round(speedKmh * 100) / 100.0) + " km/h ("
                            + (Math.round(speed * 100) / 100.0) + " m/s)");
                } else {
                    nextLine().addSegment("Speed: " + (Math.round(speed * 10) / 10.0) + " m/s (H: "
                            + (Math.round(speedHorizontal * 10) / 10.0) + " | V: "
                            + (Math.round(speedVertical * 10) / 10.0) + ")");
                }
            }

            // Facing
            if (CompactF3PlusConfig.showFacing.get()) {
                float yaw = player.getYRot() % 360;
                if (yaw < 0)
                    yaw += 360;
                String[] dirs = { "South", "Southwest", "West", "Northwest", "North", "Northeast", "East",
                        "Southeast" };
                // Axis the player is moving along when walking forward, same index order.
                String[] axes = { "+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z" };
                int dirIndex = Math.round(yaw / 45f) % 8;
                nextLine().addSegment("Facing: " + dirs[dirIndex] + " (" + axes[dirIndex] + ", "
                        + (Math.round(yaw * 10) / 10.0) + "\u00B0)");
            }

            // Pitch
            if (CompactF3PlusConfig.showPitch.get()) {
                float pitch = player.getXRot();
                nextLine().addSegment("Pitch: " + (Math.round(pitch * 10) / 10.0) + "\u00B0");
            }

            // Time + Day
            boolean bTime = CompactF3PlusConfig.showTime.get();
            boolean bDay = CompactF3PlusConfig.showDay.get();
            if (bTime || bDay) {
                long totalTicks = player.level().getDayTime();
                String timeLine = "";
                if (bTime) {
                    long ticks = totalTicks % 24000;
                    int hour = (int) ((ticks / 1000 + 6) % 24);
                    int minute = (int) (ticks % 1000 * 60 / 1000);
                    timeLine += "Time: " + (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
                }
                if (bDay) {
                    long day = totalTicks / 24000;
                    if (!timeLine.isEmpty())
                        timeLine += " | ";
                    timeLine += "Day: " + day;
                }
                if (!timeLine.isEmpty()) {
                    nextLine().addSegment(timeLine);
                }
            }

            // Light
            if (CompactF3PlusConfig.showLight.get()) {
                BlockPos blockPos = player.blockPosition();
                int blockLight = player.level().getBrightness(LightLayer.BLOCK, blockPos);
                int skyLight = player.level().getBrightness(LightLayer.SKY, blockPos);
                // Hostile mobs can spawn where block light is at or below the dimension's
                // limit (0 in the Overworld since 1.18). A limit of 15 means light never
                // stops them (the Nether), so there is nothing to warn about there.
                int spawnLimit = player.level().dimensionType().monsterSpawnBlockLightLimit();
                boolean mobsCanSpawn = spawnLimit < 15 && blockLight <= spawnLimit;
                if (useColors && mobsCanSpawn) {
                    HudLine line = nextLine();
                    line.addSegment("Light: ");
                    line.addSegment(String.valueOf(blockLight), 0xFF5555);
                    line.addSegment(" block | " + skyLight + " sky");
                } else {
                    nextLine().addSegment("Light: " + blockLight + " block | " + skyLight + " sky");
                }
            }

            // Biome
            if (CompactF3PlusConfig.showBiome.get()) {
                ResourceKey<Biome> biomeKey = player.level().getBiome(player.blockPosition()).unwrapKey().orElse(null);
                String biome = biomeKey != null ? biomeKey.location().toString() : "unknown";
                nextLine().addSegment("Biome: " + biome);
            }

            // Dimension
            if (CompactF3PlusConfig.showDimension.get()) {
                String dimension = player.level().dimension().location().toString();
                nextLine().addSegment("Dimension: " + dimension);
            }

            // Music Track
            if (CompactF3PlusConfig.showMusicTrack.get() && currentMusicInstance != null) {
                if (mc.getSoundManager().isActive(currentMusicInstance)) {
                    try {
                        if (currentMusicInstance.getSound() != null
                                && currentMusicInstance.getSound().getLocation() != null) {
                            String refined = formatTrackName(
                                    currentMusicInstance.getSound().getLocation().getPath());
                            if (!refined.equals("Unknown")) {
                                currentMusicTrackName = refined;
                            }
                        } else if (currentMusicTrackName.equals("Unknown")) {
                            currentMusicTrackName = formatTrackName(currentMusicInstance.getLocation().getPath());
                        }
                    } catch (Exception ignored) {
                    }
                    nextLine().addSegment("Music: " + currentMusicTrackName);
                } else {
                    currentMusicInstance = null;
                    currentMusicTrackName = "";
                }
            }

            // Durability
            if (CompactF3PlusConfig.showDurability.get()) {
                String durLine = "";
                ItemStack mainHand = player.getMainHandItem();
                if (mainHand.isDamageableItem() && mainHand.isDamaged()) {
                    durLine += (mainHand.getMaxDamage() - mainHand.getDamageValue()) + "/" + mainHand.getMaxDamage();
                }
                ItemStack offHand = player.getOffhandItem();
                if (offHand.isDamageableItem() && offHand.isDamaged()) {
                    if (!durLine.isEmpty())
                        durLine += " | ";
                    durLine += (offHand.getMaxDamage() - offHand.getDamageValue()) + "/" + offHand.getMaxDamage();
                }
                if (!durLine.isEmpty()) {
                    nextLine().addSegment("Durability: " + durLine);
                }
            }

            // Crop growth and the targeted-block line share one crosshair pick.
            BlockState targetState = null;
            if ((CompactF3PlusConfig.showCropGrowth.get() || CompactF3PlusConfig.showTargetBlock.get())
                    && mc.hitResult instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK) {
                targetState = player.level().getBlockState(hit.getBlockPos());
            }

            // Crop Growth
            if (CompactF3PlusConfig.showCropGrowth.get() && targetState != null) {
                Property<?> ageProp = targetState.getProperties().stream()
                        .filter(p -> p.getName().equals("age")).findFirst().orElse(null);
                if (ageProp instanceof IntegerProperty intProp) {
                    int age = targetState.getValue(intProp);
                    int maxAge = intProp.getPossibleValues().stream().max(Integer::compareTo).orElse(age);
                    int percent = (int) (((float) age / maxAge) * 100);
                    nextLine().addSegment("Crop Age: " + age + "/" + maxAge + " (" + percent + "%)");
                }
            }

            // Targeted block — registry id, so modded blocks resolve too.
            if (CompactF3PlusConfig.showTargetBlock.get() && targetState != null) {
                HudLine line = nextLine();
                line.addSegment("Block: " + BuiltInRegistries.BLOCK.getKey(targetState.getBlock()));
                if (CompactF3PlusConfig.showTargetProperties.get()) {
                    String props = targetState.getValues().entrySet().stream()
                            .map(e -> e.getKey().getName() + "=" + propertyValueName(e.getKey(), e.getValue()))
                            .collect(Collectors.joining(", "));
                    if (!props.isEmpty()) {
                        line.addSegment(" [" + props + "]", 0xAAAAAA);
                    }
                }
            }

            // Targeted fluid needs its OWN pick: mc.hitResult clips with
            // ClipContext.Fluid.NONE and passes straight through water, so reusing it
            // would leave this line permanently empty.
            if (CompactF3PlusConfig.showTargetFluid.get()) {
                HitResult fluidHit = player.pick(player.blockInteractionRange(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false), true);
                if (fluidHit instanceof BlockHitResult fluidBlockHit
                        && fluidHit.getType() == HitResult.Type.BLOCK) {
                    FluidState fluid = player.level().getFluidState(fluidBlockHit.getBlockPos());
                    if (!fluid.isEmpty()) {
                        nextLine().addSegment("Fluid: " + BuiltInRegistries.FLUID.getKey(fluid.getType()));
                    }
                }
            }

            // Targeted entity
            if (CompactF3PlusConfig.showTargetEntity.get() && mc.crosshairPickEntity != null) {
                nextLine().addSegment("Entity: "
                        + BuiltInRegistries.ENTITY_TYPE.getKey(mc.crosshairPickEntity.getType()));
            }

            if (currentLineIndex == 0)
                return;

            // Draw
            int lineHeight = 10;

            int maxWidth = 0;
            for (int i = 0; i < currentLineIndex; i++) {
                HudLine line = lines.get(i);
                int lineWidth = 0;
                for (int j = 0; j < line.currentSegmentIndex; j++) {
                    lineWidth += font.width(line.segments.get(j).text);
                }
                maxWidth = Math.max(maxWidth, lineWidth);
            }
            int padding = 4;

            // Anchor the measured box to the configured corner. Offsets are the gap
            // between the box edge and that corner, so the panel never drifts off
            // screen when it grows.
            int boxWidth = maxWidth + padding * 2;
            int boxHeight = currentLineIndex * lineHeight + padding * 2;
            int screenWidth = mc.getWindow().getGuiScaledWidth();
            int screenHeight = mc.getWindow().getGuiScaledHeight();
            int anchor = CompactF3PlusConfig.hudAnchor.get();
            boolean anchorRight = anchor == 1 || anchor == 3;
            boolean anchorBottom = anchor == 2 || anchor == 3;

            int boxX = anchorRight
                    ? screenWidth - boxWidth - CompactF3PlusConfig.hudOffsetX.get()
                    : CompactF3PlusConfig.hudOffsetX.get();
            int boxY = anchorBottom
                    ? screenHeight - boxHeight - CompactF3PlusConfig.hudOffsetY.get()
                    : CompactF3PlusConfig.hudOffsetY.get();

            int drawX = boxX + padding;
            int drawY = boxY + padding;

            int opacitySetting = CompactF3PlusConfig.backgroundOpacity.get();
            int alphaInt = (int) ((opacitySetting / 100.0f) * 255.0f);
            int bgColor = (alphaInt << 24) | 0x000000;

            event.getGuiGraphics().fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, bgColor);

            boolean drawShadow = CompactF3PlusConfig.textShadow.get();
            for (int i = 0; i < currentLineIndex; i++) {
                HudLine line = lines.get(i);
                int x = drawX;
                for (int j = 0; j < line.currentSegmentIndex; j++) {
                    TextSegment seg = line.segments.get(j);
                    event.getGuiGraphics().drawString(font, seg.text, x, drawY, seg.color, drawShadow);
                    x += font.width(seg.text);
                }
                drawY += lineHeight;
            }
        }
    }
}
