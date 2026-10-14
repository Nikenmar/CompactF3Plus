package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.item.ItemStack;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.config.HudOptions;

/** Session and ping, speed, facing, pitch, music and durability. */
final class PlayerLines {
    private static final String[] DIRECTIONS = {
            "South", "Southwest", "West", "Northwest", "North", "Northeast", "East", "Southeast" };
    // The axis walking forward moves along, same index order as DIRECTIONS.
    private static final String[] AXES = { "+Z", "-X +Z", "-X", "-X -Z", "-Z", "+X -Z", "+X", "+X +Z" };

    static void session(HudFrame f) {
        boolean session = HudOptions.showSession.get();
        boolean ping = HudOptions.showPing.get();
        if (!session && !ping)
            return;
        StringBuilder line = new StringBuilder();
        if (session) {
            long seconds = (System.currentTimeMillis() - CompactF3Plus.sessionStartMillis()) / 1000;
            line.append("Session: ").append(WorldLines.twoDigits(seconds / 3600)).append(':')
                    .append(WorldLines.twoDigits(seconds % 3600 / 60)).append(':')
                    .append(WorldLines.twoDigits(seconds % 60));
        }
        // Ping means nothing against the integrated server.
        if (ping && !f.mc.isLocalServer() && f.mc.getConnection() != null) {
            PlayerInfo info = f.mc.getConnection().getPlayerInfo(f.player.getUUID());
            if (info != null) {
                if (!line.isEmpty())
                    line.append(" | ");
                line.append("Ping: ").append(info.getLatency()).append(" ms");
            }
        }
        if (!line.isEmpty())
            f.lines.add(line.toString());
    }

    // Distance moved over the last tick, times 20 ticks per second.
    static void speed(HudFrame f) {
        if (!HudOptions.showSpeed.get())
            return;
        double dx = f.player.getX() - f.player.xo;
        double dy = f.player.getY() - f.player.yo;
        double dz = f.player.getZ() - f.player.zo;
        double total = Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
        double horizontal = Math.sqrt(dx * dx + dz * dz) * 20.0;
        double vertical = dy * 20.0;

        if (HudOptions.detailedSpeed.get()) {
            f.lines.add("Speed:");
            f.lines.add(" - Horizontal: " + kmhAndMs(horizontal));
            f.lines.add(" - Vertical: " + kmhAndMs(vertical));
            f.lines.add(" - Total Speed: " + kmhAndMs(total));
        } else {
            f.lines.add("Speed: " + round1(total) + " m/s (H: " + round1(horizontal) + " | V: " + round1(vertical) + ")");
        }
    }

    static void facing(HudFrame f) {
        if (!HudOptions.showFacing.get())
            return;
        float yaw = f.player.getYRot() % 360;
        if (yaw < 0)
            yaw += 360;
        int index = Math.round(yaw / 45f) % 8;
        f.lines.add("Facing: " + DIRECTIONS[index] + " (" + AXES[index] + ", " + round1(yaw) + "°)");
    }

    static void pitch(HudFrame f) {
        if (HudOptions.showPitch.get())
            f.lines.add("Pitch: " + round1(f.player.getXRot()) + "°");
    }

    static void music(HudFrame f) {
        if (!HudOptions.showMusicTrack.get())
            return;
        String title = MusicTracker.nowPlaying(f.mc);
        if (title != null)
            f.lines.add("Music: " + title);
    }

    // Only damaged items: a full bar is not worth a line.
    static void durability(HudFrame f) {
        if (!HudOptions.showDurability.get())
            return;
        StringBuilder line = new StringBuilder();
        appendDurability(line, f.player.getMainHandItem());
        appendDurability(line, f.player.getOffhandItem());
        if (!line.isEmpty())
            f.lines.add("Durability: " + line);
    }

    private static void appendDurability(StringBuilder line, ItemStack stack) {
        if (!stack.isDamageableItem() || !stack.isDamaged())
            return;
        if (!line.isEmpty())
            line.append(" | ");
        line.append(stack.getMaxDamage() - stack.getDamageValue()).append('/').append(stack.getMaxDamage());
    }

    private static String kmhAndMs(double metresPerSecond) {
        return round2(metresPerSecond * 3.6) + " km/h (" + round2(metresPerSecond) + " m/s)";
    }

    private static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static double round2(double value) {
        return Math.round(value * 100) / 100.0;
    }

    private PlayerLines() {
    }
}
