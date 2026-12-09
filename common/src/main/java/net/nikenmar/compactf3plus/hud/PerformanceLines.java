package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.server.IntegratedServer;
import net.nikenmar.compactf3plus.FlowgenBridge;
import net.nikenmar.compactf3plus.FrameStats;
import net.nikenmar.compactf3plus.ServerTpsEstimator;
import net.nikenmar.compactf3plus.config.HudOptions;

/** FPS, Flowgen frames, RAM / Lag / TPS, GPU and CPU. */
final class PerformanceLines {

    static void fps(HudFrame f) {
        if (!HudOptions.showFps.get())
            return;
        int fps = f.mc.getFps();
        int avg = FrameStats.avgFps(fps);
        double ms = Fmt.round1(1000.0 / Math.max(fps, 1));

        int fpsColor;
        if (FrameStats.avgFpsSamples() >= FrameStats.MIN_AVG_SAMPLES && avg > 0) {
            // Relative to this machine's own average: green within 80% of it, yellow
            // within 50%, red below.
            float ratio = (float) fps / avg;
            fpsColor = ratio >= 0.80f ? HudLines.GREEN : ratio >= 0.50f ? HudLines.YELLOW : HudLines.RED;
        } else {
            // Absolute fallback while the average is still filling.
            fpsColor = fps > 60 ? HudLines.GREEN : fps >= 30 ? HudLines.YELLOW : HudLines.RED;
        }

        HudLines.Line line = f.lines.next()
                .add("FPS: ")
                .add(String.valueOf(fps), f.color(fpsColor))
                .add(" (" + avg + " avg) " + ms + " ms");
        if (HudOptions.showOnePercentLow.get()) {
            int low = FrameStats.onePercentLow();
            if (low > 0)
                line.add(" | 1% low: " + low);
        }
    }

    // What frame generation actually put on screen, measured by Flowgen itself. The FPS
    // line counts rendered frames, only half the story once a generator sits in the
    // pipeline; and with replaceF3 on, Flowgen's own decorated debug line is never drawn
    // because the vanilla screen it decorates is suppressed. Named after the backend, as
    // Flowgen's own line is: MCFG for MCFlow, LSFG for Lossless Scaling. Without Flowgen
    // the line does not exist rather than sitting at zero.
    static void flowgen(HudFrame f) {
        if (!HudOptions.showFlowgen.get())
            return;
        FlowgenBridge.Reading flowgen = FlowgenBridge.read();
        if (flowgen == null || flowgen.framesPerSecond() <= 0)
            return;
        // Green while generated frames arrive; yellow when the takeover is up but only
        // passing the game's own frames through, where a generator that stopped hides.
        int color = flowgen.generating() ? HudLines.GREEN : HudLines.YELLOW;
        f.lines.next()
                .add(flowgen.label() + ": ")
                .add(String.valueOf(flowgen.framesPerSecond()), f.color(color))
                .add(" fps" + (flowgen.generating() ? " (generating)" : " (passing)"));
    }

    static void system(HudFrame f) {
        boolean ram = HudOptions.showSystem.get();
        boolean lag = HudOptions.showLag.get();
        boolean tps = HudOptions.showTps.get();
        if (!ram && !lag && !tps)
            return;

        HudLines.Line line = f.lines.next();
        if (ram) {
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
            line.add("RAM: " + usedMb + "/" + rt.maxMemory() / 1024 / 1024 + " MB");
        }
        if (lag) {
            double stutter = FrameStats.stutterPercent(FrameStats.avgFps(f.mc.getFps()));
            int color = stutter >= 10.0 ? HudLines.RED : stutter >= 5.0 ? HudLines.YELLOW : HudLines.GREEN;
            separate(line);
            line.add("Lag: ").add(Fmt.round1(stutter) + "%", f.color(color));
        }
        if (tps)
            tps(f, line);
        // Only TPS was asked for and there is no reading yet: no line at all.
        f.lines.dropLastIfEmpty();
    }

    // Singleplayer and LAN hosts read their own server's tick time. On a remote server
    // that number does not exist client-side, so it is estimated from the server's time
    // syncs and marked "~". Either way it is capped at the rate the server is set to
    // (/tick rate), not at a hard-coded 20.
    private static void tps(HudFrame f, HudLines.Line line) {
        IntegratedServer server = f.mc.getSingleplayerServer();
        double tps;
        String label;
        float target;
        if (server != null) {
            target = server.tickRateManager().tickrate();
            tps = Math.min(target, 1_000_000_000.0 / Math.max(server.getAverageTickTimeNanos(), 1));
            label = "TPS: ";
        } else {
            target = f.level.tickRateManager().tickrate();
            tps = Math.min(ServerTpsEstimator.estimate(), target);
            label = "~TPS: ";
        }
        if (Double.isNaN(tps))
            return;
        // Thresholds scale with the target so a server on /tick rate 40 is not "red at 20".
        double ratio = tps / target;
        int color = ratio < 0.75 ? HudLines.RED : ratio < 0.95 ? HudLines.YELLOW : HudLines.GREEN;
        separate(line);
        line.add(label).add(String.valueOf(Fmt.round1(tps)), f.color(color));
    }

    static void gpu(HudFrame f) {
        if (HudOptions.showGpu.get())
            f.lines.add("GPU: " + HardwareInfo.gpuName());
    }

    static void cpu(HudFrame f) {
        if (HudOptions.showCpu.get())
            f.lines.add("CPU: " + HardwareInfo.cpuName());
    }

    private static void separate(HudLines.Line line) {
        if (!line.isEmpty())
            line.add(" | ");
    }

    private PerformanceLines() {
    }
}
