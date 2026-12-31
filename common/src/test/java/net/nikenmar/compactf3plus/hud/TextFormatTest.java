package net.nikenmar.compactf3plus.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The small text helpers behind the biome, dimension, music, entity and number readings. */
class TextFormatTest {

    @Test
    void vanillaNamesUseTheTranslation() {
        assertEquals("Dark Forest", DisplayNames.format("minecraft", "dark_forest", "Dark Forest", null));
        assertEquals("Тёмный лес", DisplayNames.format("minecraft", "dark_forest", "Тёмный лес", null));
    }

    @Test
    void moddedNamesShowTheModsName() {
        assertEquals("Forest (Biomes O' Plenty)",
                DisplayNames.format("biomesoplenty", "forest", "Forest", "Biomes O' Plenty"));
        assertEquals("Twilight Forest (The Twilight Forest)",
                DisplayNames.format("twilightforest", "twilight_forest", null, " The Twilight Forest "));
    }

    @Test
    void withoutAModNameTheNamespaceIsTitleCased() {
        // A datapack: no mod has the namespace as its id.
        assertEquals("Sandstone Valley (Terralith)",
                DisplayNames.format("terralith", "sandstone_valley", "Sandstone Valley", null));
        assertEquals("Forest (Biomes O Plenty)", DisplayNames.format("biomes_o_plenty", "forest", null, "  "));
        // A mod that declares no name reports its id.
        assertEquals("Forest (Biomesoplenty)",
                DisplayNames.format("biomesoplenty", "forest", "Forest", "biomesoplenty"));
    }

    @Test
    void untranslatedIdsAreTitleCased() {
        assertEquals("Overworld", DisplayNames.format("minecraft", "overworld", null, null));
        assertEquals("The Nether", DisplayNames.format("minecraft", "the_nether", null, null));
        assertEquals("The End", DisplayNames.format("minecraft", "the_end", "  ", null));
        assertEquals("Andesite Caves (Terralith)",
                DisplayNames.format("terralith", "cave/andesite_caves", null, null));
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
        assertEquals("35/180", WorldLines.entityCounts("35/180"));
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
