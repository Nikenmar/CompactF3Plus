package net.nikenmar.compactf3plus;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Settings screen built from vanilla parts only, laid out like the game's own option
 * screens: a tab bar (as in Create World), and per tab a scrolling list of two-column
 * rows grouped under section headings (as in Video Settings).
 * <p>
 * Each toggle's tooltip is the comment of its config entry, so the TOML file and the
 * screen explain an option in the same words. Options that only matter while another is
 * on (1% low needs FPS, the gizmo needs Replace F3, ...) sit next to that option and are
 * greyed out while it is off.
 */
public class CompactF3PlusConfigScreen extends Screen {
    private static final int COLUMN_WIDTH = 150;
    private static final int COLUMN_GAP = 10;
    private static final int ROW_WIDTH = COLUMN_WIDTH * 2 + COLUMN_GAP;
    private static final int ROW_HEIGHT = 22;
    private static final int BUTTON_HEIGHT = 20;

    private static final Component ON = Component.literal("ON").withStyle(ChatFormatting.GREEN);
    private static final Component OFF = Component.literal("OFF").withStyle(ChatFormatting.GRAY);
    // Index order must match CompactF3PlusConfig.hudAnchor.
    private static final String[] ANCHOR_NAMES = {"Top Left", "Top Right", "Bottom Left", "Bottom Right"};
    private static final List<Integer> ANCHOR_VALUES = List.of(0, 1, 2, 3);

    // Kept across openings so the screen comes back on the tab it was left on.
    private static int lastTabIndex = 0;

    private final Screen parent;
    // Re-created in init(): the screen is re-initialised after the reset prompt, and
    // a layout that survived would collect a second set of footer buttons.
    private HeaderAndFooterLayout layout;
    private TabManager tabManager;
    private TabNavigationBar tabNavigationBar;
    private Tab[] tabs;
    private final List<Runnable> dependencies = new ArrayList<>();

    public CompactF3PlusConfigScreen(Screen parent) {
        super(Component.literal("Compact F3 Plus Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        dependencies.clear();
        layout = new HeaderAndFooterLayout(this);
        tabManager = new TabManager(this::addRenderableWidget, this::removeWidget);

        tabs = new Tab[] { performanceTab(), worldTab(), detailsTab(), displayTab() };
        tabNavigationBar = TabNavigationBar.builder(tabManager, width).addTabs(tabs).build();
        addRenderableWidget(tabNavigationBar);

        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(Component.literal("Reset All..."), btn -> confirmReset())
                .width(COLUMN_WIDTH).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
                .width(COLUMN_WIDTH).build());
        layout.visitWidgets(widget -> {
            widget.setTabOrderGroup(1);
            addRenderableWidget(widget);
        });

        tabNavigationBar.selectTab(Math.min(lastTabIndex, tabs.length - 1), false);
        refreshDependencies();
        repositionElements();
    }

    // Layout only, so resizing the window keeps scroll position and tab.
    @Override
    public void repositionElements() {
        if (tabNavigationBar == null)
            return;
        tabNavigationBar.setWidth(width);
        tabNavigationBar.arrangeElements();
        int top = tabNavigationBar.getRectangle().bottom();
        layout.setHeaderHeight(top);
        layout.arrangeElements();
        tabManager.setTabArea(new ScreenRectangle(0, top, width, height - layout.getFooterHeight() - top));
    }

    // ---- Tabs ----

    private SettingsTab performanceTab() {
        SettingsTab tab = new SettingsTab("Performance");
        tab.section("Frame Rate");
        CycleButton<Boolean> fps = toggle("FPS", CompactF3PlusConfig.showFps);
        tab.row(fps, requires(toggle("1% Low", CompactF3PlusConfig.showOnePercentLow), fps));
        tab.row(toggle("Lag", CompactF3PlusConfig.showLag), toggle("LSFG", CompactF3PlusConfig.showLsfg));
        tab.section("System");
        tab.row(toggle("RAM", CompactF3PlusConfig.showSystem), toggle("TPS", CompactF3PlusConfig.showTps));
        tab.row(toggle("GPU", CompactF3PlusConfig.showGpu), toggle("CPU", CompactF3PlusConfig.showCpu));
        return tab;
    }

    private SettingsTab worldTab() {
        SettingsTab tab = new SettingsTab("World");
        tab.section("Location");
        tab.row(toggle("Coordinates", CompactF3PlusConfig.showCoords),
                toggle("Nether Coords", CompactF3PlusConfig.showNetherCoords));
        tab.row(toggle("Chunk / Slime", CompactF3PlusConfig.showSubchunk),
                toggle("Dimension", CompactF3PlusConfig.showDimension));
        tab.row(toggle("Facing", CompactF3PlusConfig.showFacing), toggle("Pitch", CompactF3PlusConfig.showPitch));
        tab.section("Movement");
        CycleButton<Boolean> speed = toggle("Speed", CompactF3PlusConfig.showSpeed);
        tab.row(speed, requires(toggle("Detailed", CompactF3PlusConfig.detailedSpeed), speed));
        tab.section("Environment");
        tab.row(toggle("Time", CompactF3PlusConfig.showTime), toggle("Day", CompactF3PlusConfig.showDay));
        tab.row(toggle("Light", CompactF3PlusConfig.showLight), toggle("Biome", CompactF3PlusConfig.showBiome));
        tab.row(toggle("Local Difficulty", CompactF3PlusConfig.showLocalDifficulty), null);
        return tab;
    }

    private SettingsTab detailsTab() {
        SettingsTab tab = new SettingsTab("Details");
        tab.section("Looking At");
        CycleButton<Boolean> block = toggle("Block", CompactF3PlusConfig.showTargetBlock);
        tab.row(block, requires(toggle("Block States", CompactF3PlusConfig.showTargetProperties), block));
        tab.row(toggle("Fluid", CompactF3PlusConfig.showTargetFluid),
                toggle("Entity", CompactF3PlusConfig.showTargetEntity));
        tab.row(toggle("Crop Growth", CompactF3PlusConfig.showCropGrowth), null);
        tab.section("Nearby");
        tab.row(toggle("Entities", CompactF3PlusConfig.showEntities),
                toggle("Dropped Items", CompactF3PlusConfig.showDroppedItems));
        tab.section("Session");
        tab.row(toggle("Play Time", CompactF3PlusConfig.showSession), toggle("Ping", CompactF3PlusConfig.showPing));
        tab.row(toggle("Durability", CompactF3PlusConfig.showDurability),
                toggle("Music", CompactF3PlusConfig.showMusicTrack));
        return tab;
    }

    private SettingsTab displayTab() {
        SettingsTab tab = new SettingsTab("Display");
        tab.section("Behavior");
        CycleButton<Boolean> replaceF3 = toggle("Replace F3", CompactF3PlusConfig.replaceF3);
        tab.row(replaceF3, requires(toggle("Gizmo", CompactF3PlusConfig.showGizmo), replaceF3));
        tab.row(toggle("Start Enabled", CompactF3PlusConfig.enabledByDefault), null);
        tab.section("Style");
        tab.row(toggle("Colors", CompactF3PlusConfig.colorIndicators),
                toggle("Text Shadow", CompactF3PlusConfig.textShadow));
        tab.wide(slider("Background Opacity", CompactF3PlusConfig.backgroundOpacity, 0, 100, "%", ROW_WIDTH));
        tab.section("Position");
        tab.wide(anchorButton());
        tab.row(slider("Offset X", CompactF3PlusConfig.hudOffsetX, 0, CompactF3PlusConfig.MAX_HUD_OFFSET, " px",
                        COLUMN_WIDTH),
                slider("Offset Y", CompactF3PlusConfig.hudOffsetY, 0, CompactF3PlusConfig.MAX_HUD_OFFSET, " px",
                        COLUMN_WIDTH));
        return tab;
    }

    // ---- Widgets ----

    private CycleButton<Boolean> toggle(String label, ModConfigSpec.BooleanValue value) {
        Tooltip tooltip = tooltipFor(value);
        return CycleButton.booleanBuilder(ON, OFF)
                .withInitialValue(value.get())
                .withTooltip(v -> tooltip)
                .create(0, 0, COLUMN_WIDTH, BUTTON_HEIGHT, Component.literal(label), (btn, v) -> {
                    value.set(v);
                    CompactF3PlusConfig.SPEC.save();
                    refreshDependencies();
                });
    }

    // The config comment, joined onto one paragraph; Tooltip wraps it to width.
    private static Tooltip tooltipFor(ModConfigSpec.ConfigValue<?> value) {
        String comment = value.getSpec().getComment();
        if (comment == null || comment.isBlank())
            return null;
        return Tooltip.create(Component.literal(comment.replace('\n', ' ')));
    }

    // The config value is called `setting` because the slider's own position field is
    // already named `value` inside the anonymous class.
    private AbstractSliderButton slider(String label, ModConfigSpec.IntValue setting, int min, int max,
            String suffix, int sliderWidth) {
        return new AbstractSliderButton(0, 0, sliderWidth, BUTTON_HEIGHT,
                sliderText(label, setting.get(), suffix), (double) (setting.get() - min) / (max - min)) {
            @Override
            protected void updateMessage() {
                setMessage(sliderText(label, setting.get(), suffix));
            }

            @Override
            protected void applyValue() {
                setting.set(min + (int) Math.round(this.value * (max - min)));
            }

            // Written to disk once the knob is let go, not on every step of a drag.
            // Keyboard changes are covered by the save in removed().
            @Override
            public void onRelease(double mouseX, double mouseY) {
                super.onRelease(mouseX, mouseY);
                CompactF3PlusConfig.SPEC.save();
            }
        };
    }

    private static Component sliderText(String label, int value, String suffix) {
        return Component.literal(label + ": " + value + suffix);
    }

    private CycleButton<Integer> anchorButton() {
        return CycleButton.<Integer>builder(i -> Component.literal(ANCHOR_NAMES[i]))
                .withValues(ANCHOR_VALUES)
                .withInitialValue(CompactF3PlusConfig.hudAnchor.get())
                .create(0, 0, ROW_WIDTH, BUTTON_HEIGHT, Component.literal("Anchor"), (btn, v) -> {
                    CompactF3PlusConfig.hudAnchor.set(v);
                    CompactF3PlusConfig.SPEC.save();
                });
    }

    // Greys `child` out whenever the toggle it belongs to is off.
    private <W extends AbstractWidget> W requires(W child, CycleButton<Boolean> parentToggle) {
        dependencies.add(() -> child.active = parentToggle.getValue());
        return child;
    }

    private void refreshDependencies() {
        dependencies.forEach(Runnable::run);
    }

    // ---- Screen plumbing ----

    private void confirmReset() {
        minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed)
                CompactF3PlusConfig.resetToDefaults();
            // Re-initialising rebuilds every widget from the (possibly reset) values.
            minecraft.setScreen(this);
        }, Component.literal("Reset Compact F3 Plus settings?"),
                Component.literal("Every option, including HUD position, goes back to its default.")));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Ctrl+Tab / Ctrl+1..4 switch tabs, as on vanilla tabbed screens.
        return tabNavigationBar.keyPressed(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderMenuBackground(GuiGraphics guiGraphics) {
        // Same header treatment as Create World on the title screen; in a world the
        // default blurred backdrop already reads as a header.
        if (minecraft.level == null) {
            guiGraphics.blit(CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0.0F, 0.0F,
                    width, layout.getHeaderHeight(), 16, 16);
            renderMenuBackground(guiGraphics, 0, layout.getHeaderHeight(), width, height);
        } else {
            super.renderMenuBackground(guiGraphics);
        }
    }

    @Override
    public void removed() {
        lastTabIndex = tabNavigationBar == null ? 0 : currentTabIndex();
        CompactF3PlusConfig.SPEC.save();
    }

    private int currentTabIndex() {
        int index = List.of(tabs).indexOf(tabManager.getCurrentTab());
        return Math.max(index, 0);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // ---- Tab + list ----

    private final class SettingsTab implements Tab {
        private final Component title;
        private final SettingsList list;

        SettingsTab(String title) {
            this.title = Component.literal(title);
            this.list = new SettingsList(Minecraft.getInstance());
        }

        void section(String name) {
            list.add(new Row(Component.literal(name), List.of()));
        }

        void row(AbstractWidget left, AbstractWidget right) {
            list.add(new Row(null, right == null ? List.of(left) : List.of(left, right)));
        }

        void wide(AbstractWidget widget) {
            list.add(new Row(null, List.of(widget)));
        }

        @Override
        public Component getTabTitle() {
            return title;
        }

        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
            consumer.accept(list);
        }

        @Override
        public void doLayout(ScreenRectangle rectangle) {
            list.updateSizeAndPosition(rectangle.width(), rectangle.height(), rectangle.top());
        }
    }

    private static final class SettingsList extends ContainerObjectSelectionList<Row> {
        SettingsList(Minecraft minecraft) {
            super(minecraft, 0, 0, 0, ROW_HEIGHT);
            this.centerListVertically = false;
        }

        void add(Row row) {
            addEntry(row);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        // Only the footer edge: the tab bar already draws the header separator, and
        // leaves a gap in it under the selected tab that a second line would close.
        @Override
        protected void renderListSeparators(GuiGraphics guiGraphics) {
            guiGraphics.blit(minecraft.level == null ? Screen.FOOTER_SEPARATOR : Screen.INWORLD_FOOTER_SEPARATOR,
                    getX(), getBottom(), 0.0F, 0.0F, getWidth(), 2, 32, 2);
        }
    }

    /** A section heading (heading set, no widgets) or a row of one or two widgets. */
    private static final class Row extends ContainerObjectSelectionList.Entry<Row> {
        private static final int HEADING_COLOR = 0xFFE0C060;
        private static final int RULE_COLOR = 0x40FFFFFF;

        private final Component heading;
        private final List<AbstractWidget> widgets;

        Row(Component heading, List<AbstractWidget> widgets) {
            this.heading = heading;
            this.widgets = widgets;
        }

        @Override
        public void render(GuiGraphics guiGraphics, int index, int top, int left, int width, int height,
                int mouseX, int mouseY, boolean hovering, float partialTick) {
            // getRowLeft() is the row's real left edge plus 2.
            int x = left - 2;
            if (heading != null) {
                var font = Minecraft.getInstance().font;
                int textWidth = font.width(heading);
                int textX = x + (ROW_WIDTH - textWidth) / 2;
                int textY = top + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1;
                int ruleY = textY + font.lineHeight / 2 - 1;
                guiGraphics.fill(x, ruleY, textX - 6, ruleY + 1, RULE_COLOR);
                guiGraphics.fill(textX + textWidth + 6, ruleY, x + ROW_WIDTH, ruleY + 1, RULE_COLOR);
                guiGraphics.drawString(font, heading, textX, textY, HEADING_COLOR, false);
                return;
            }
            for (int i = 0; i < widgets.size(); i++) {
                AbstractWidget widget = widgets.get(i);
                widget.setPosition(x + i * (COLUMN_WIDTH + COLUMN_GAP), top);
                widget.render(guiGraphics, mouseX, mouseY, partialTick);
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }
}
