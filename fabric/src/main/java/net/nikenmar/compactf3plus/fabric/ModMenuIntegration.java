package net.nikenmar.compactf3plus.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.nikenmar.compactf3plus.screen.CompactF3PlusConfigScreen;

/**
 * Config button in Mod Menu. Only Mod Menu loads the "modmenu" entrypoint, so without
 * Mod Menu installed this class is never touched.
 */
public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return CompactF3PlusConfigScreen::new;
    }
}
