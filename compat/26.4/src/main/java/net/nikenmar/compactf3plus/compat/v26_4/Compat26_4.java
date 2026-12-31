package net.nikenmar.compactf3plus.compat.v26_4;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.nikenmar.compactf3plus.compat.Compat;

import java.util.List;
import java.util.function.Consumer;

/** Minecraft 26.4 and 26.4.1: the GUI extractor carries the mouse and frame context. */
public final class Compat26_4 implements Compat {

    @Override
    public boolean usesGuiExtractorContext() {
        return true;
    }

    @Override
    public boolean isGizmoEntry(Object entry) {
        return DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR.equals(entry);
    }

    @Override
    public void drawWidget(AbstractWidget widget, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        widget.extractRenderState(graphics);
    }

    @Override
    public int mouseX(GuiGraphicsExtractor graphics) {
        return graphics.mouseX();
    }

    @Override
    public <T> CycleButton<T> cycle(CycleButton.Builder<T> builder, List<T> values, Tooltip tooltip,
                                    int width, int height, Component label, Consumer<T> onChange) {
        if (values != null)
            builder.withValues(values);
        if (tooltip != null)
            builder.withTooltip(v -> tooltip);
        return builder.create(0, 0, width, height, label, (button, value) -> onChange.accept(value));
    }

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
        return mc.levelExtractor.getRenderedEntityCount() + "/" + mc.levelExtractor.getTotalEntityCount();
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
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    @Override
    public TabBar createTabBar(TabManager tabManager, int width, NamedTab... tabs) {
        MenuTabBar.Builder builder = MenuTabBar.builder(tabManager, width);
        for (NamedTab tab : tabs)
            builder.addTab(tab.getTabTitle(), tab);
        MenuTabBar bar = builder.build();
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
