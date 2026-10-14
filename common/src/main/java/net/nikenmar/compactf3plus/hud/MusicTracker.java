package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Remembers the music or record that started playing last, fed by each platform's
 * "sound played" hook, and turns its sound path into a readable title.
 */
public final class MusicTracker {
    private static SoundInstance current;
    private static String title = "";

    /** Every played sound passes through here; only music and records are kept. */
    public static void onSoundPlayed(SoundInstance sound) {
        if (sound != null && (sound.getSource() == SoundSource.MUSIC || sound.getSource() == SoundSource.RECORDS)) {
            current = sound;
            title = "Unknown";
        }
    }

    /** The title while it is still playing, otherwise null. */
    static String nowPlaying(Minecraft mc) {
        if (current == null)
            return null;
        if (!mc.getSoundManager().isActive(current)) {
            current = null;
            title = "";
            return null;
        }
        // The concrete sound file is only resolved once the instance starts playing, so
        // the title is refined on the first frames it is available.
        try {
            if (current.getSound() != null && current.getSound().getLocation() != null) {
                String refined = format(current.getSound().getLocation().getPath());
                if (!refined.equals("Unknown"))
                    title = refined;
            } else if (title.equals("Unknown")) {
                title = format(current.getLocation().getPath());
            }
        } catch (RuntimeException ignored) {
            // A sound that does not resolve keeps its last title.
        }
        return title;
    }

    // "music/game/swamp/aerie" -> "Aerie"; "records/pigstep" -> "Pigstep".
    private static String format(String rawPath) {
        if (rawPath == null)
            return "Unknown";
        String[] parts = rawPath.split("[/.]");
        StringBuilder sb = new StringBuilder();
        for (String word : parts[parts.length - 1].split("_")) {
            if (word.isEmpty())
                continue;
            if (sb.length() > 0)
                sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return sb.toString();
    }

    private MusicTracker() {
    }
}
