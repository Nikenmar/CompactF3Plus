package net.nikenmar.compactf3plus.compat;

import net.minecraft.SharedConstants;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Everything the mod uses that differs between the Minecraft 26.x versions it runs on.
 * <p>
 * The rest of the code is compiled once and must produce the same bytecode against every
 * supported version (the build checks this). Whatever cannot, because a method moved or
 * changed its signature, or a constant changed its value and would be inlined, goes
 * through this interface instead. Each implementation lives in its own module, compiled
 * against its own Minecraft version, and only the one matching the running game is ever
 * loaded.
 */
public interface Compat {

    /** The implementation for the running game, picked once on first use. */
    static Compat get() {
        return Holder.INSTANCE;
    }

    /** Whether the player hid the HUD (F1). */
    boolean isHudHidden(Minecraft mc);

    /** Opens a screen, or closes the current one with null. */
    void setScreen(Minecraft mc, Screen screen);

    /** The camera the level is rendered from. */
    Camera mainCamera(Minecraft mc);

    /** The ItemEntity type. */
    EntityType<ItemEntity> itemEntityType();

    /** Vanilla's own render check for an entity: distance and an inflated frustum test. */
    boolean shouldRender(Minecraft mc, ItemEntity entity, Frustum frustum, double camX, double camY, double camZ,
            float partialTick);

    /** LevelRenderer's entity debug string: "E: rendered/total, ...". */
    String entityStatistics(Minecraft mc);

    /** The name the graphics driver reports for the GPU the game renders on. */
    String gpuRenderer();

    /** The CPU line vanilla F3 shows: "threads x model". */
    String cpuInfo();

    /** The button number of the left mouse button in mouse events. */
    int leftMouseButton();

    /**
     * Draws a GUI texture (RenderPipelines.GUI_TEXTURED). The pipeline type moved package in
     * 26.3, which changes the descriptor of every blit call.
     */
    void blitTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int width,
            int height, int textureWidth, int textureHeight);

    /** A tab bar over the given tabs, as wide as the screen. */
    TabBar createTabBar(TabManager tabManager, int width, Tab... tabs);

    /**
     * The tab bar of a screen. Its class and builder changed in 26.2 (MenuTabBar), and on
     * 26.1 it is not even a widget, so the screen only sees this.
     */
    interface TabBar {
        /** The object to add to the screen as a renderable widget. */
        Object widget();

        void arrange(int width);

        /** The y just below the bar, where the tab content starts. */
        int bottom();

        void selectTab(int index, boolean playSound);

        boolean keyPressed(KeyEvent event);
    }

    final class Holder {
        static final Compat INSTANCE = load();

        // 26.1.x share one implementation, as do 26.2.x and 26.3.x: patch releases do not
        // change the API this mod uses (checked at build time for every listed version).
        private static Compat load() {
            String version = SharedConstants.getCurrentVersion().id();
            String impl;
            if (version.startsWith("26.1"))
                impl = "v26_1.Compat26_1";
            else if (version.startsWith("26.2"))
                impl = "v26_2.Compat26_2";
            else if (version.startsWith("26.3"))
                impl = "v26_3.Compat26_3";
            else
                throw new IllegalStateException("Compact F3 Plus does not support Minecraft " + version);
            try {
                return (Compat) Class.forName(Compat.class.getPackageName() + "." + impl)
                        .getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Compact F3 Plus: no compat layer for Minecraft " + version, e);
            }
        }

        private Holder() {
        }
    }
}
