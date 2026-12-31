package net.nikenmar.compactf3plus.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.nikenmar.compactf3plus.LsfgBridge;
import net.nikenmar.compactf3plus.compat.Compat;
import net.nikenmar.compactf3plus.config.BoolOption;
import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.IntOption;
import net.nikenmar.compactf3plus.hud.HudLine;
import net.nikenmar.compactf3plus.hud.LineOrder;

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
 * <p>
 * The last tab, Order, lists the lines that are switched on, top to bottom, to be dragged
 * or moved with arrows into the order the HUD draws them in.
 */
public class CompactF3PlusConfigScreen extends Screen {
    private static final Identifier WORLD_FOOTER =
            Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");
    private static final int COLUMN_WIDTH = 150;
    private static final int COLUMN_GAP = 10;
    private static final int ROW_WIDTH = COLUMN_WIDTH * 2 + COLUMN_GAP;
    private static final int ROW_HEIGHT = 22;
    private static final int BUTTON_HEIGHT = 20;

    private static final Component ON = Component.literal("ON").withStyle(ChatFormatting.GREEN);
    private static final Component OFF = Component.literal("OFF").withStyle(ChatFormatting.GRAY);
    // Index order must match HudOptions.hudAnchor.
    private static final String[] ANCHOR_NAMES = {"Top Left", "Top Right", "Bottom Left", "Bottom Right"};
    private static final List<Integer> ANCHOR_VALUES = List.of(0, 1, 2, 3);

    // Kept across openings so the screen comes back on the tab it was left on.
    private static int lastTabIndex = 0;

    private final Screen parent;
    // Re-created in init(): the screen is re-initialised after the reset prompt, and
    // a layout that survived would collect a second set of footer buttons.
    private HeaderAndFooterLayout layout;
    private TabManager tabManager;
    private Compat.TabBar tabBar;
    private Compat.NamedTab[] tabs;
    private OrderTab orderTab;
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

        orderTab = new OrderTab();
        tabs = new Compat.NamedTab[] { performanceTab(), worldTab(), detailsTab(), displayTab(), orderTab };
        // A toggle switched on or off elsewhere adds or removes a line here.
        dependencies.add(orderTab::refresh);
        // The tab bar's class and builder changed in 26.2; Compat builds the right one.
        tabBar = Compat.get().createTabBar(tabManager, width, tabs);
        addRenderableWidgetUnchecked(tabBar.widget());

        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(Component.literal("Reset All..."), btn -> confirmReset())
                .width(COLUMN_WIDTH).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
                .width(COLUMN_WIDTH).build());
        layout.visitWidgets(widget -> {
            widget.setTabOrderGroup(1);
            addRenderableWidget(widget);
        });

        tabBar.selectTab(Math.min(lastTabIndex, tabs.length - 1), false);
        refreshDependencies();
        repositionElements();
    }

    // Layout only, so resizing the window keeps scroll position and tab.
    @Override
    public void repositionElements() {
        if (tabBar == null)
            return;
        tabBar.arrange(width);
        int top = tabBar.bottom();
        layout.setHeaderHeight(top);
        layout.arrangeElements();
        tabManager.setTabArea(new ScreenRectangle(0, top, width, height - layout.getFooterHeight() - top));
    }

    // The tab bar is a widget on 26.2+ but not on 26.1; either way it is a renderable,
    // narratable listener, which is all addRenderableWidget needs at run time.
    @SuppressWarnings("unchecked")
    private <T extends GuiEventListener & net.minecraft.client.gui.components.Renderable & NarratableEntry> void addRenderableWidgetUnchecked(
            Object widget) {
        addRenderableWidget((T) widget);
    }

    // ---- Tabs ----

    private SettingsTab performanceTab() {
        SettingsTab tab = new SettingsTab("Performance");
        tab.section("Frame Rate");
        CycleButton<Boolean> fps = toggle("FPS", HudOptions.showFps);
        tab.row(fps, requires(toggle("1% Low", HudOptions.showOnePercentLow), fps));
        // The LSFG line only exists with LSFGMine installed, so neither does its toggle.
        tab.row(toggle("Lag", HudOptions.showLag),
                LsfgBridge.isInstalled() ? toggle("LSFG", HudOptions.showLsfg) : null);
        tab.section("System");
        tab.row(toggle("RAM", HudOptions.showSystem), toggle("TPS", HudOptions.showTps));
        tab.row(toggle("GPU", HudOptions.showGpu), toggle("CPU", HudOptions.showCpu));
        return tab;
    }

    private SettingsTab worldTab() {
        SettingsTab tab = new SettingsTab("World");
        tab.section("Location");
        tab.row(toggle("Coordinates", HudOptions.showCoords),
                toggle("Nether Coords", HudOptions.showNetherCoords));
        tab.row(toggle("Chunk / Slime", HudOptions.showSubchunk),
                toggle("Dimension", HudOptions.showDimension));
        tab.row(toggle("Facing", HudOptions.showFacing), toggle("Pitch", HudOptions.showPitch));
        tab.section("Movement");
        CycleButton<Boolean> speed = toggle("Speed", HudOptions.showSpeed);
        tab.row(speed, requires(toggle("Detailed", HudOptions.detailedSpeed), speed));
        tab.section("Environment");
        tab.row(toggle("Time", HudOptions.showTime), toggle("Day", HudOptions.showDay));
        tab.row(toggle("Light", HudOptions.showLight), toggle("Biome", HudOptions.showBiome));
        tab.row(toggle("Local Difficulty", HudOptions.showLocalDifficulty), null);
        return tab;
    }

    private SettingsTab detailsTab() {
        SettingsTab tab = new SettingsTab("Details");
        tab.section("Looking At");
        CycleButton<Boolean> block = toggle("Block", HudOptions.showTargetBlock);
        tab.row(block, requires(toggle("Block States", HudOptions.showTargetProperties), block));
        tab.row(toggle("Fluid", HudOptions.showTargetFluid),
                toggle("Entity", HudOptions.showTargetEntity));
        tab.row(toggle("Crop Growth", HudOptions.showCropGrowth), null);
        tab.section("Nearby");
        CycleButton<Boolean> dropped = toggle("Dropped Items", HudOptions.showDroppedItems);
        tab.row(dropped, requires(toggle("All Nearby", HudOptions.showAllDroppedItems), dropped));
        tab.row(toggle("Entities", HudOptions.showEntities), null);
        tab.section("Session");
        tab.row(toggle("Play Time", HudOptions.showSession), toggle("Ping", HudOptions.showPing));
        tab.row(toggle("Durability", HudOptions.showDurability),
                toggle("Music", HudOptions.showMusicTrack));
        return tab;
    }

    private SettingsTab displayTab() {
        SettingsTab tab = new SettingsTab("Display");
        tab.section("Behavior");
        CycleButton<Boolean> replaceF3 = toggle("Replace F3", HudOptions.replaceF3);
        tab.row(replaceF3, requires(toggle("Gizmo", HudOptions.showGizmo), replaceF3));
        tab.row(toggle("Start Enabled", HudOptions.enabledByDefault), null);
        tab.section("Style");
        tab.row(toggle("Colors", HudOptions.colorIndicators),
                toggle("Text Shadow", HudOptions.textShadow));
        tab.wide(slider("Background Opacity", HudOptions.backgroundOpacity, 0, 100, "%", ROW_WIDTH));
        tab.section("Position");
        tab.wide(anchorButton());
        tab.row(slider("Offset X", HudOptions.hudOffsetX, 0, HudOptions.MAX_HUD_OFFSET, " px",
                        COLUMN_WIDTH),
                slider("Offset Y", HudOptions.hudOffsetY, 0, HudOptions.MAX_HUD_OFFSET, " px",
                        COLUMN_WIDTH));
        return tab;
    }

    // ---- Widgets ----

    private CycleButton<Boolean> toggle(String label, BoolOption value) {
        return Compat.get().cycle(CycleButton.booleanBuilder(ON, OFF, value.get()), null, tooltipFor(value),
                COLUMN_WIDTH, BUTTON_HEIGHT, Component.literal(label), v -> {
                    value.set(v);
                    HudOptions.save();
                    refreshDependencies();
                });
    }

    // The config comment as one paragraph; Tooltip wraps it to width.
    private static Tooltip tooltipFor(BoolOption option) {
        String description = option.description();
        return description.isBlank() ? null : Tooltip.create(Component.literal(description));
    }

    // The config value is called `setting` because the slider's own position field is
    // already named `value` inside the anonymous class.
    private AbstractSliderButton slider(String label, IntOption setting, int min, int max,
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
            public void onRelease(MouseButtonEvent event) {
                super.onRelease(event);
                HudOptions.save();
            }
        };
    }

    private static Component sliderText(String label, int value, String suffix) {
        return Component.literal(label + ": " + value + suffix);
    }

    private CycleButton<Integer> anchorButton() {
        var builder = CycleButton.<Integer>builder(i -> Component.literal(ANCHOR_NAMES[i]), HudOptions.hudAnchor.get());
        return Compat.get().cycle(builder, ANCHOR_VALUES, null, ROW_WIDTH, BUTTON_HEIGHT,
                Component.literal("Anchor"), v -> {
                    HudOptions.hudAnchor.set(v);
                    HudOptions.save();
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
        Compat.get().setScreen(minecraft, new ConfirmScreen(confirmed -> {
            if (confirmed)
                HudOptions.resetToDefaults();
            // Re-initialising rebuilds every widget from the (possibly reset) values.
            Compat.get().setScreen(minecraft, this);
        }, Component.literal("Reset Compact F3 Plus settings?"),
                Component.literal("Every option, including HUD position and line order, goes back to its default.")));
    }

    // A drag in the Order tab ends wherever the button comes up, even outside the list.
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (event.button() == Compat.get().leftMouseButton() && orderTab != null)
            orderTab.drop();
        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Ctrl+Tab / Ctrl+1..5 switch tabs, as on vanilla tabbed screens.
        return tabBar.keyPressed(event) || super.keyPressed(event);
    }

    @Override
    protected void extractMenuBackground(GuiGraphicsExtractor graphics) {
        // Same header treatment as Create World on the title screen; in a world the
        // default blurred backdrop already reads as a header.
        if (minecraft.level == null) {
            Compat.get().blitTexture(graphics, CreateWorldScreen.TAB_HEADER_BACKGROUND, 0, 0, 0.0F, 0.0F,
                    width, layout.getHeaderHeight(), 16, 16);
            extractMenuBackground(graphics, 0, layout.getHeaderHeight(), width, height);
        } else {
            super.extractMenuBackground(graphics);
        }
    }

    @Override
    public void removed() {
        lastTabIndex = tabBar == null ? 0 : currentTabIndex();
        HudOptions.save();
    }

    private int currentTabIndex() {
        int index = List.of(tabs).indexOf(tabManager.getCurrentTab());
        return Math.max(index, 0);
    }

    @Override
    public void onClose() {
        Compat.get().setScreen(minecraft, parent);
    }

    // ---- Tab + list ----

    private final class SettingsTab implements Compat.NamedTab {
        private final Component title;
        private final SettingsList list;
        private final FrameLayout layout = new FrameLayout();

        SettingsTab(String title) {
            this.title = Component.literal(title);
            this.list = new SettingsList(Minecraft.getInstance());
            layout.addChild(list);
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
        public Component getTabExtraNarration() {
            return Component.empty();
        }

        // Tab#getLayout exists from 26.2 on; on 26.1 this is simply unused.
        public Layout getLayout() {
            return layout;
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

    private static class TabList<E extends ContainerObjectSelectionList.Entry<E>> extends ContainerObjectSelectionList<E> {
        TabList(Minecraft minecraft) {
            super(minecraft, 0, 0, 0, ROW_HEIGHT);
            this.centerListVertically = false;
        }

        void add(E row) {
            addEntry(row);
        }

        // Keeps the scroll position, unlike building a new list.
        void set(List<E> rows) {
            replaceEntries(rows);
            refreshScrollAmount();
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        // Only the footer edge: the tab bar already draws the header separator, and
        // leaves a gap in it under the selected tab that a second line would close.
        @Override
        protected void extractListSeparators(GuiGraphicsExtractor graphics) {
            Compat.get().blitTexture(graphics,
                    minecraft.level == null ? Screen.FOOTER_SEPARATOR : WORLD_FOOTER,
                    getX(), getBottom(), 0.0F, 0.0F, getWidth(), 2, 32, 2);
        }
    }

    private static final class SettingsList extends TabList<Row> {
        SettingsList(Minecraft minecraft) {
            super(minecraft);
        }
    }

    // Vanilla calls the first overload up to 26.3 and the second from 26.4 on.
    // In 26.4 widgets read mouse position and time directly from the extractor.
    private abstract static class ConfigRow<E extends ConfigRow<E>> extends ContainerObjectSelectionList.Entry<E> {
        public final void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            draw(graphics, mouseX, mouseY, hovering, partialTick);
        }

        public final void extractContent(GuiGraphicsExtractor graphics, boolean hovering) {
            draw(graphics, Compat.get().mouseX(graphics), 0, hovering, 0);
        }

        abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering, float partialTick);
    }

    /** A section heading (heading set, no widgets) or a row of one or two widgets. */
    private static final class Row extends ConfigRow<Row> {
        private static final int HEADING_COLOR = 0xFFE0C060;
        private static final int RULE_COLOR = 0x40FFFFFF;

        private final Component heading;
        private final List<AbstractWidget> widgets;

        Row(Component heading, List<AbstractWidget> widgets) {
            this.heading = heading;
            this.widgets = widgets;
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            int x = getX();
            int top = getContentY();
            if (heading != null) {
                var font = Minecraft.getInstance().font;
                int textWidth = font.width(heading);
                int textX = x + (ROW_WIDTH - textWidth) / 2;
                int textY = top + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1;
                int ruleY = textY + font.lineHeight / 2 - 1;
                graphics.fill(x, ruleY, textX - 6, ruleY + 1, RULE_COLOR);
                graphics.fill(textX + textWidth + 6, ruleY, x + ROW_WIDTH, ruleY + 1, RULE_COLOR);
                graphics.text(font, heading, textX, textY, HEADING_COLOR, false);
                return;
            }
            for (int i = 0; i < widgets.size(); i++) {
                AbstractWidget widget = widgets.get(i);
                widget.setPosition(x + i * (COLUMN_WIDTH + COLUMN_GAP), top);
                Compat.get().drawWidget(widget, graphics, mouseX, mouseY, partialTick);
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

    // ---- Order tab ----

    private static final int ARROW_WIDTH = 20;
    private static final int ARROW_GAP = 2;
    // Width of the part of a line row that starts a drag: everything left of the arrows.
    private static final int GRIP_WIDTH = ROW_WIDTH - 2 * ARROW_WIDTH - 2 * ARROW_GAP;
    private static final int HEADER_ROWS = 2;
    private static final int LINE_COLOR = 0xFFFFFFFF;
    private static final int DRAGGED_COLOR = 0xFFFFFF55;
    private static final int HINT_COLOR = 0xFFA0A0A0;

    private final class OrderTab implements Compat.NamedTab {
        private final OrderList list = new OrderList(Minecraft.getInstance());
        private final Button reset = Button.builder(Component.literal("Reset Order"), btn -> {
            LineOrder.reset();
            refresh();
        }).width(ROW_WIDTH).tooltip(Tooltip.create(Component.literal(
                "Put the lines back in their default order. Which lines are on does not change.")))
                .build();
        // The switched-on lines, top to bottom.
        private final FrameLayout layout = new FrameLayout();
        private List<HudLine> lines = List.of();
        private HudLine dragged;
        private int dropIndex;

        OrderTab() {
            layout.addChild(list);
            refresh();
        }

        // Rows only follow the line at their position, so they are rebuilt only when the
        // number of lines changes, never under the mouse in the middle of a click.
        void refresh() {
            lines = LineOrder.enabled();
            if (list.children().size() == HEADER_ROWS + lines.size())
                return;
            List<OrderRow> rows = new ArrayList<>();
            rows.add(new ButtonRow(reset));
            rows.add(new HintRow(lines.isEmpty()
                    ? "Switch some lines on to arrange them"
                    : "Drag a line, or use the arrows (Shift: to the end)"));
            for (int i = 0; i < lines.size(); i++)
                rows.add(new LineRow(i));
            list.set(rows);
        }

        // During a drag, the order the lines will have once it is dropped.
        List<HudLine> shown() {
            if (dragged == null)
                return lines;
            List<HudLine> preview = new ArrayList<>(lines);
            preview.remove(dragged);
            preview.add(Math.min(dropIndex, preview.size()), dragged);
            return preview;
        }

        void move(int index, boolean up) {
            if (index >= lines.size())
                return;
            int target = Minecraft.getInstance().hasShiftDown() ? (up ? 0 : lines.size() - 1) : index + (up ? -1 : 1);
            LineOrder.moveTo(lines.get(index), target);
            refresh();
        }

        void startDrag(int index) {
            if (index < lines.size()) {
                dragged = lines.get(index);
                dropIndex = index;
            }
        }

        void dragTo(int index) {
            dropIndex = Math.clamp(index, 0, Math.max(lines.size() - 1, 0));
        }

        void drop() {
            if (dragged == null)
                return;
            HudLine line = dragged;
            dragged = null;
            LineOrder.moveTo(line, dropIndex);
            refresh();
        }

        @Override
        public Component getTabTitle() {
            return Component.literal("Order");
        }

        @Override
        public Component getTabExtraNarration() {
            return Component.empty();
        }

        // Tab#getLayout exists from 26.2 on; on 26.1 this is simply unused.
        public Layout getLayout() {
            return layout;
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

    private final class OrderList extends TabList<OrderRow> {
        OrderList(Minecraft minecraft) {
            super(minecraft);
        }

        // A press on a line's name, left of its arrows, picks the line up.
        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.button() == Compat.get().leftMouseButton() && isMouseOver(event.x(), event.y())
                    && getEntryAtPosition(event.x(), event.y()) instanceof LineRow row
                    && event.x() < row.getX() + GRIP_WIDTH) {
                orderTab.startDrag(row.index);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
            if (orderTab.dragged == null)
                return super.mouseDragged(event, dragX, dragY);
            // Held above or below the list: scroll it along.
            if (event.y() < getY())
                setScrollAmount(scrollAmount() - ROW_HEIGHT / 2.0);
            else if (event.y() > getBottom())
                setScrollAmount(scrollAmount() + ROW_HEIGHT / 2.0);
            orderTab.dragTo(Mth.floor((event.y() - getRowTop(HEADER_ROWS)) / ROW_HEIGHT));
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            if (orderTab.dragged != null) {
                orderTab.drop();
                return true;
            }
            return super.mouseReleased(event);
        }
    }

    private abstract static class OrderRow extends ConfigRow<OrderRow> {
    }

    private static final class ButtonRow extends OrderRow {
        private final AbstractWidget widget;

        ButtonRow(AbstractWidget widget) {
            this.widget = widget;
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            widget.setPosition(getX(), getContentY());
            Compat.get().drawWidget(widget, graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(widget);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(widget);
        }
    }

    private static final class HintRow extends OrderRow {
        private final Component text;

        HintRow(String text) {
            this.text = Component.literal(text);
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            var font = Minecraft.getInstance().font;
            graphics.text(font, text, getX() + (ROW_WIDTH - font.width(text)) / 2,
                    getContentY() + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, HINT_COLOR, false);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    /** The line at one position of the order: whichever line is there now. */
    private final class LineRow extends OrderRow {
        private final int index;
        private final Button up;
        private final Button down;

        LineRow(int index) {
            this.index = index;
            this.up = Button.builder(Component.literal("\u25B2"), btn -> orderTab.move(index, true))
                    .size(ARROW_WIDTH, BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(Component.literal("Move up (Shift: to the top)")))
                    .build();
            this.down = Button.builder(Component.literal("\u25BC"), btn -> orderTab.move(index, false))
                    .size(ARROW_WIDTH, BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(Component.literal("Move down (Shift: to the bottom)")))
                    .build();
        }

        @Override
        void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            List<HudLine> shown = orderTab.shown();
            if (index >= shown.size())
                return;
            HudLine line = shown.get(index);
            boolean picked = line == orderTab.dragged;
            int x = getX();
            int top = getContentY();
            boolean overGrip = orderTab.dragged == null && hovering && mouseX < x + GRIP_WIDTH;
            graphics.fill(x, top, x + GRIP_WIDTH, top + BUTTON_HEIGHT,
                    picked ? 0x60FFFFFF : overGrip ? 0x40FFFFFF : 0x20FFFFFF);
            var font = Minecraft.getInstance().font;
            graphics.text(font, "\u2261  " + (index + 1) + ". " + line.label(), x + 6,
                    top + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, picked ? DRAGGED_COLOR : LINE_COLOR, false);

            boolean idle = orderTab.dragged == null;
            up.active = idle && index > 0;
            down.active = idle && index < shown.size() - 1;
            up.setPosition(x + GRIP_WIDTH + ARROW_GAP, top);
            down.setPosition(x + GRIP_WIDTH + ARROW_GAP + ARROW_WIDTH + ARROW_GAP, top);
            Compat.get().drawWidget(up, graphics, mouseX, mouseY, partialTick);
            Compat.get().drawWidget(down, graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(up, down);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(up, down);
        }
    }
}
