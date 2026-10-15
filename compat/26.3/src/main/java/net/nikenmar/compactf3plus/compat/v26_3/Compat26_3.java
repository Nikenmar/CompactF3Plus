package net.nikenmar.compactf3plus.compat.v26_3;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.nikenmar.compactf3plus.compat.Compat;

/** Minecraft 26.3: render devices moved to renderpearl, input to SDL. */
public final class Compat26_3 implements Compat {

    @Override
    public boolean isHudHidden(Minecraft mc) {
        return mc.gui.hud.isHidden();
    }

    @Override
    public void setScreen(Minecraft mc, Screen screen) {
        mc.setScreenAndShow(screen);
    }

    @Override
    public Camera mainCamera(Minecraft mc) {
        return mc.gameRenderer.mainCamera();
    }

    @Override
    public EntityType<ItemEntity> itemEntityType() {
        return EntityTypes.ITEM;
    }

    @Override
    public boolean shouldRender(Minecraft mc, ItemEntity entity, Frustum frustum, double camX, double camY,
            double camZ, float partialTick) {
        return mc.getEntityRenderDispatcher().shouldRender(entity, frustum, camX, camY, camZ, partialTick);
    }

    @Override
    public String entityStatistics(Minecraft mc) {
        return mc.levelExtractor.entityStatistics();
    }

    @Override
    public String gpuRenderer() {
        return RenderSystem.getDevice().getDeviceInfo().name();
    }

    @Override
    public String cpuInfo() {
        return DebugEntrySystemSpecs.getCpuInfo();
    }

    @Override
    public int leftMouseButton() {
        return InputConstants.MOUSE_BUTTON_LEFT;
    }

    @Override
    public void blitTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v,
            int width, int height, int textureWidth, int textureHeight) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    @Override
    public TabBar createTabBar(TabManager tabManager, int width, Tab... tabs) {
        MenuTabBar bar = MenuTabBar.builder(tabManager, width).addTabs(tabs).build();
        return new TabBar() {
            @Override
            public Object widget() {
                return bar;
            }

            @Override
            public void arrange(int newWidth) {
                bar.arrangeElements(newWidth);
            }

            @Override
            public int bottom() {
                return bar.getRectangle().bottom();
            }

            @Override
            public void selectTab(int index, boolean playSound) {
                bar.selectTab(index, playSound);
            }

            @Override
            public boolean keyPressed(KeyEvent event) {
                return bar.keyPressed(event);
            }
        };
    }
}
