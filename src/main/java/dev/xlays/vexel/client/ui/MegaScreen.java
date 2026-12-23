package dev.xlays.vexel.client.ui;

import dev.xlays.vexel.client.hud.HudElement;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.Pager;
import dev.xlays.vexel.module.Setting;
import dev.xlays.vexel.module.TextSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The client menu: one window with a tab per category and the items of that tab split into
 * pages (Page 1 / 3, with Prev and Next buttons) instead of a scrolling list. The "..." button on
 * a module opens its settings, which are paged the same way.
 */
public final class MegaScreen extends Screen {
    private static final int TITLE_H = 16;
    private static final int TAB_H = 18;
    private static final int FOOTER_H = 24;
    private static final int PAD = 8;
    private static final int GAP = 6;
    private static final int ROW_H = 22;
    private static final int WIDGET_H = 20;

    private static int rememberedTab;
    private static final int[] REMEMBERED_PAGE = new int[16];

    private record Entry(String name, String description, BooleanSupplier on, Runnable toggle, List<Setting> settings) {
    }

    private record Tab(String name, List<Entry> entries) {
    }

    private record Label(String text, int x, int y) {
    }

    private final List<Tab> tabs = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final Runnable onClosed;

    private int tab;
    private int page;
    private int pageCount = 1;
    private Entry settingsFor;

    private int winX;
    private int winY;
    private int winW;
    private int winH;
    private int innerX;
    private int innerW;
    private int contentTop;
    private int contentBottom;

    public MegaScreen(ModuleManager manager, List<HudElement> hud, Runnable onClosed) {
        super(Component.literal("Vexel"));
        this.onClosed = onClosed;
        for (Category category : Category.values()) {
            List<Entry> entries = new ArrayList<>();
            for (Module module : manager.modules(category)) {
                entries.add(new Entry(module.name(), module.description(), module::isEnabled, module::toggle,
                        module.settings()));
            }
            if (!entries.isEmpty()) {
                tabs.add(new Tab(category.displayName(), entries));
            }
        }
        List<Entry> hudEntries = new ArrayList<>();
        for (HudElement element : hud) {
            hudEntries.add(new Entry(element.name(), element.description(), element::isEnabled, element::toggle,
                    element.settings()));
        }
        if (!hudEntries.isEmpty()) {
            tabs.add(new Tab("HUD", hudEntries));
        }
        tab = Math.max(0, Math.min(rememberedTab, tabs.size() - 1));
        page = REMEMBERED_PAGE[tab];
    }

    @Override
    protected void init() {
        labels.clear();
        winW = Math.min(width - 16, 460);
        winH = Math.min(height - 16, 250);
        winX = (width - winW) / 2;
        winY = (height - winH) / 2;
        innerX = winX + PAD;
        innerW = winW - PAD * 2;
        contentTop = winY + TITLE_H + TAB_H + 8;
        contentBottom = winY + winH - FOOTER_H;
        tab = Math.max(0, Math.min(tab, tabs.size() - 1));

        int tabWidth = (winW - 8) / tabs.size();
        for (int i = 0; i < tabs.size(); i++) {
            int index = i;
            addRenderableWidget(new FlatButton(winX + 4 + i * tabWidth, winY + TITLE_H + 2, tabWidth - 2, TAB_H,
                    tabs.get(i).name(), FlatButton.Style.TAB, () -> tab == index, b -> switchTab(index)));
        }

        if (settingsFor == null) {
            buildEntries();
        } else {
            buildSettings();
        }
        buildFooter();
    }

    private void buildEntries() {
        List<Entry> entries = tabs.get(tab).entries();
        int columns = innerW >= 300 ? 2 : 1;
        int perPage = Pager.perPage(contentBottom - contentTop, ROW_H, columns);
        pageCount = Pager.pageCount(entries.size(), perPage);
        page = Pager.clamp(page, entries.size(), perPage);
        REMEMBERED_PAGE[tab] = page;

        int columnWidth = (innerW - GAP * (columns - 1)) / columns;
        int from = Pager.start(page, perPage);
        int to = Pager.end(page, perPage, entries.size());
        for (int i = from; i < to; i++) {
            int local = i - from;
            int x = innerX + (local % columns) * (columnWidth + GAP);
            int y = contentTop + (local / columns) * ROW_H;
            addEntry(entries.get(i), x, y, columnWidth);
        }
    }

    private void addEntry(Entry entry, int x, int y, int columnWidth) {
        boolean hasSettings = !entry.settings().isEmpty();
        int toggleWidth = hasSettings ? columnWidth - 22 : columnWidth;
        FlatButton toggle = new FlatButton(x, y, toggleWidth, WIDGET_H, entry.name(), FlatButton.Style.ROW,
                entry.on(), b -> entry.toggle().run());
        toggle.setTooltip(Tooltip.create(Component.literal(entry.description())));
        addRenderableWidget(toggle);
        if (hasSettings) {
            FlatButton open = new FlatButton(x + toggleWidth + 2, y, 20, WIDGET_H, "...", FlatButton.Style.SMALL, null,
                    b -> {
                        settingsFor = entry;
                        page = 0;
                        rebuildWidgets();
                    });
            open.setTooltip(Tooltip.create(Component.literal("Settings for " + entry.name())));
            addRenderableWidget(open);
        }
    }

    private void buildSettings() {
        List<Setting> settings = settingsFor.settings();
        int perPage = Pager.perPage(contentBottom - contentTop, ROW_H, 1);
        pageCount = Pager.pageCount(settings.size(), perPage);
        page = Pager.clamp(page, settings.size(), perPage);

        int from = Pager.start(page, perPage);
        int to = Pager.end(page, perPage, settings.size());
        for (int i = from; i < to; i++) {
            int y = contentTop + (i - from) * ROW_H;
            Setting setting = settings.get(i);
            switch (setting) {
                case BoolSetting bool -> addRenderableWidget(new FlatButton(innerX, y, innerW, WIDGET_H, bool.name(),
                        FlatButton.Style.ROW, bool::get, b -> bool.set(!bool.get())));
                case NumberSetting number -> addRenderableWidget(new SettingSlider(innerX, y, innerW, WIDGET_H, number));
                case TextSetting text -> {
                    int labelWidth = Math.min(110, innerW / 3);
                    labels.add(new Label(text.name(), innerX + 2, y + 6));
                    EditBox box = new EditBox(font, innerX + labelWidth, y, innerW - labelWidth, WIDGET_H,
                            Component.literal(text.name()));
                    box.setMaxLength(800);
                    box.setValue(text.get());
                    box.setResponder(text::set);
                    addRenderableWidget(box);
                }
                default -> {
                }
            }
        }
    }

    private void buildFooter() {
        int y = winY + winH - FOOTER_H + 3;
        int center = winX + winW / 2;
        FlatButton previous = new FlatButton(center - 78, y, 50, WIDGET_H - 2, "< Prev", FlatButton.Style.SMALL, null,
                b -> changePage(-1));
        previous.active = page > 0;
        addRenderableWidget(previous);
        FlatButton next = new FlatButton(center + 28, y, 50, WIDGET_H - 2, "Next >", FlatButton.Style.SMALL, null,
                b -> changePage(1));
        next.active = page < pageCount - 1;
        addRenderableWidget(next);
        if (settingsFor != null) {
            addRenderableWidget(new FlatButton(innerX, y, 56, WIDGET_H - 2, "Back", FlatButton.Style.SMALL, null, b -> {
                settingsFor = null;
                page = REMEMBERED_PAGE[tab];
                rebuildWidgets();
            }));
        }
    }

    private void switchTab(int index) {
        rememberedTab = index;
        tab = index;
        page = REMEMBERED_PAGE[index];
        settingsFor = null;
        rebuildWidgets();
    }

    private void changePage(int delta) {
        page += delta;
        if (settingsFor == null) {
            REMEMBERED_PAGE[tab] = Math.max(0, page);
        }
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Theme.DIM);
        graphics.fill(winX - 1, winY - 1, winX + winW + 1, winY + winH + 1, Theme.BORDER);
        graphics.fill(winX, winY, winX + winW, winY + winH, Theme.BODY);
        graphics.fill(winX, winY, winX + winW, winY + TITLE_H, Theme.TITLE_BAR);
        graphics.fill(winX, winY + TITLE_H, winX + winW, winY + TITLE_H + TAB_H + 4, Theme.TAB_STRIP);
        graphics.fill(winX, winY + winH - FOOTER_H, winX + winW, winY + winH - FOOTER_H + 1, Theme.BORDER);

        Font f = font;
        String title = settingsFor == null ? "Vexel" : "Vexel  >  " + settingsFor.name();
        graphics.drawString(f, title, winX + 6, winY + (TITLE_H - f.lineHeight) / 2 + 1, Theme.ACCENT, false);
        String hint = "Esc to close";
        graphics.drawString(f, hint, winX + winW - f.width(hint) - 6, winY + (TITLE_H - f.lineHeight) / 2 + 1,
                Theme.TEXT_DIM, false);

        String pageText = "Page " + (page + 1) + " / " + pageCount;
        graphics.drawString(f, pageText, winX + (winW - f.width(pageText)) / 2,
                winY + winH - FOOTER_H + 3 + (WIDGET_H - 2 - f.lineHeight) / 2 + 1, Theme.TEXT, false);

        for (Label label : labels) {
            graphics.drawString(f, label.text(), label.x(), label.y(), Theme.TEXT, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        onClosed.run();
    }
}
