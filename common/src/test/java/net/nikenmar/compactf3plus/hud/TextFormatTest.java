package net.nikenmar.compactf3plus.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The small text helpers behind the biome, dimension, music, entity and number readings. */
class TextFormatTest {

    @Test
    void vanillaNamesUseTheTranslation() {
        assertEquals("Dark Forest", DisplayNames.format("minecraft", "dark_forest", "Dark Forest"));
        assertEquals("Тёмный лес", DisplayNames.format("minecraft", "dark_forest", "Тёмный лес"));
    }

    @Test
    void moddedNamesKeepTheirNamespace() {
        assertEquals("Forest (biomesoplenty)", DisplayNames.format("biomesoplenty", "forest", "Forest"));
        assertEquals("Twilight Forest (twilightforest)",
                DisplayNames.format("twilightforest", "twilight_forest", null));
    }

    @Test
    void untranslatedIdsAreTitleCased() {
        assertEquals("Overworld", DisplayNames.format("minecraft", "overworld", null));
        assertEquals("The Nether", DisplayNames.format("minecraft", "the_nether", null));
        assertEquals("The End", DisplayNames.format("minecraft", "the_end", "  "));
        assertEquals("Andesite Caves (terralith)", DisplayNames.format("terralith", "cave/andesite_caves", null));
        assertEquals("A B", DisplayNames.titleCase("a__b_"));
        assertEquals("_", DisplayNames.titleCase("_"));
    }

    @Test
    void musicTitles() {
        assertEquals("Aerie", MusicTracker.format("music/game/swamp/aerie"));
        assertEquals("Pigstep", MusicTracker.format("records/pigstep"));
        assertEquals("Game", MusicTracker.format("music.game"));
        assertEquals("Chrysopoeia", MusicTracker.format("music/game/nether/crimson_forest/chrysopoeia"));
        assertEquals("Left To Bloom", MusicTracker.format("music/game/left_to_bloom"));
        assertEquals("Unknown", MusicTracker.format(null));
        assertEquals("Unknown", MusicTracker.format("music/"));
    }

    @Test
    void entityCountsFromTheVanillaDebugString() {
        assertEquals("35/180", WorldLines.entityCounts("E: 35/180, SD: 12"));
        assertEquals("0/0", WorldLines.entityCounts("E: 0/0, SD: 2"));
        assertNull(WorldLines.entityCounts("Entities 35 of 180"));
        assertNull(WorldLines.entityCounts(null));
    }

    @Test
    void numbers() {
        assertEquals(12.3, Fmt.round1(12.34));
        assertEquals(-0.5, Fmt.round1(-0.46));
        assertEquals(1.57, Fmt.round2(1.5678));
        assertEquals("07", Fmt.twoDigits(7));
        assertEquals("00", Fmt.twoDigits(0));
        assertEquals("123", Fmt.twoDigits(123));
    }
}
