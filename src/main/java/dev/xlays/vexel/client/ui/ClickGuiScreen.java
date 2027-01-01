package dev.xlays.vexel.client.ui;

import dev.xlays.vexel.client.hud.HudElement;
import dev.xlays.vexel.client.hud.HudStyle;
import dev.xlays.vexel.module.Anim;
import dev.xlays.vexel.module.BlockListSetting;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.client.Updater;
import dev.xlays.vexel.module.Configurable;
import dev.xlays.vexel.module.ModuleProfiler;
import dev.xlays.vexel.module.ConfigStore;
import dev.xlays.vexel.module.GuiState;
import dev.xlays.vexel.module.Json;
import dev.xlays.vexel.module.KeyNames;
import dev.xlays.vexel.module.ModeSetting;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.ProfileManager;
import dev.xlays.vexel.module.Setting;
import dev.xlays.vexel.module.TextSetting;
import dev.xlays.vexel.module.ThemeColors;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Vexel menu: category tabs with item icons, a search box, animated switches, sliders,
 * dropdowns, text fields and keybind selectors, a scrollable list, a movable and resizable window,
 * and a Config tab for profiles. Everything is drawn directly (no widgets) and the row list is only
 * rebuilt when something changes.
 */
public final class ClickGuiScreen extends Screen {
    private enum Kind { MODULE, STYLE, HEADER, INFO, BOOL, NUMBER, MODE, OPTION, TEXT, KEYBIND, BUTTON, PROFILE, NEWPROFILE, BLOCKS }

    private record Row(Kind kind, Object a, Object b, int y, int h) {
    }

    private enum Focus { SEARCH, TEXT, NEWPROFILE }

    private enum Drag { NONE, MOVE, RESIZE, SLIDER, SCROLLBAR }

    private record Tab(String name, ItemStack icon, Category category, boolean hud, boolean config) {
    }

    private static final int HEADER_H = 28;
    private static final int SIDE_W = 96;
    private static final int PAD = 8;
    private static final int TAB_MAX_H = 28;

    private static final int BG = 0xF0121217;
    private static final int HEADER = 0xFF0C0C10;
    private static final int SIDE = 0xFF0E0E13;
    private static final int ROW = 0xFF1A1A21;
    private static final int ROW_HOT = 0xFF24242D;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xFF8E8E9A;
    private static final int OFF = 0xFF3A3A46;

    private final ModuleManager manager;
    private final List<HudElement> hud;
    private final HudStyle style;
    private final ProfileManager profiles;
    private final GuiState gui;
    private final Runnable onSave;
    private final Path guiFile;
    private final List<Tab> tabs = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final Set<Object> expanded = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Object, Float> anims = new IdentityHashMap<>();
    private final StringBuilder query = new StringBuilder();
    private final StringBuilder newProfile = new StringBuilder();

    private int tabIndex;
    private boolean dirty = true;
    private int updaterSeen = -1;
    private long profilerRefresh;
    private int contentHeight;
    private float scroll;
    private float scrollTarget;
    private float open;
    private boolean closing;
    private long lastNanos = System.nanoTime();

    private Focus focus = Focus.SEARCH;
    private TextSetting editing;
    private Configurable bindTarget;
    private ModeSetting dropdown;
    private Drag drag = Drag.NONE;
    private NumberSetting dragSetting;
    private int dragX0;
    private int dragW;
    private double dragLastX;
    private double dragLastY;
    private String status = "";
    private long statusUntil;

    public ClickGuiScreen(ModuleManager manager, List<HudElement> hud, HudStyle style, ProfileManager profiles,
                          GuiState gui, Path guiFile, Runnable onSave) {
        super(Component.literal("Vexel"));
        this.manager = manager;
        this.hud = hud;
        this.style = style;
        this.profiles = profiles;
        this.gui = gui;
        this.guiFile = guiFile;
        this.onSave = onSave;
        addTab("Combat", Items.IRON_SWORD, Category.COMBAT);
        addTab("Movement", Items.FEATHER, Category.MOVEMENT);
        addTab("Render", Items.ENDER_EYE, Category.RENDER);
        addTab("Player", Items.GOLDEN_APPLE, Category.PLAYER);
        addTab("World", Items.GRASS_BLOCK, Category.WORLD);
        addTab("Abilities", Items.ELYTRA, Category.ABILITIES);
        addTab("Misc", Items.REDSTONE, Category.MISC);
        tabs.add(new Tab("HUD", new ItemStack(Items.CLOCK), null, true, false));
        tabs.add(new Tab("Config", new ItemStack(Items.WRITABLE_BOOK), null, false, true));
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i).name().equals(gui.tab)) {
                tabIndex = i;
            }
        }
    }

    private void addTab(String name, net.minecraft.world.item.Item icon, Category category) {
        if (!manager.modules(category).isEmpty()) {
            tabs.add(new Tab(name, new ItemStack(icon), category, false, false));
        }
    }

    // ---------------------------------------------------------------- rows

    private static boolean visible(Setting s) {
        return !s.hidden();
    }

    private void rebuild() {
        dirty = false;
        rows.clear();
        int[] y = {0};
        String q = query.toString().trim().toLowerCase(Locale.ROOT);
        if (!q.isEmpty()) {
            add(y, Kind.HEADER, "Search results for \"" + query + "\"", null, 18);
            int found = 0;
            for (Module m : manager.modules()) {
                if (matches(m.name(), m.description(), q)) {
                    addConfigurable(y, m);
                    found++;
                }
            }
            for (HudElement e : hud) {
                if (matches(e.name(), e.description(), q)) {
                    addConfigurable(y, e);
                    found++;
                }
            }
            if (found == 0) {
                add(y, Kind.INFO, "Nothing matches.", null, 16);
            }
        } else {
            Tab tab = tabs.get(tabIndex);
            addUpdateRows(y);
            if (tab.config()) {
                buildConfig(y);
            } else if (tab.hud()) {
                add(y, Kind.STYLE, style, null, 24);
                if (expanded.contains(style)) {
                    addSettings(y, style);
                }
                add(y, Kind.BUTTON, "Edit HUD layout (drag elements)", (Runnable) this::openEditor, 22);
                add(y, Kind.HEADER, "Elements", null, 18);
                for (HudElement e : hud) {
                    addConfigurable(y, e);
                }
            } else {
                for (Module m : manager.modules(tab.category())) {
                    addConfigurable(y, m);
                }
            }
        }
        contentHeight = y[0] + 8;
    }

    private void addUpdateRows(int[] y) {
        switch (Updater.state()) {
            case AVAILABLE -> add(y, Kind.BUTTON, "Update available: build " + Updater.remote().build()
                    + " (you have " + Updater.current() + ")  -  click to download", (Runnable) Updater::download, 22);
            case DOWNLOADING, CHECKING -> add(y, Kind.INFO, Updater.message(), null, 16);
            case READY -> add(y, Kind.BUTTON, Updater.message() + "  -  click: update and restart",
                    (Runnable) () -> Updater.installAndQuit(Minecraft.getInstance()), 22);
            case FAILED -> add(y, Kind.BUTTON, Updater.message() + "  -  click to retry",
                    (Runnable) () -> {
                        if (Updater.remote() != null) {
                            Updater.download();
                        } else {
                            Updater.check(Updater.current());
                        }
                    }, 22);
            default -> {
                if (tabs.get(tabIndex).config()) {
                    add(y, Kind.BUTTON, Updater.message().isEmpty() ? "Check for updates" : Updater.message()
                            + "  -  click to check again", (Runnable) () -> Updater.check(Updater.current()), 22);
                }
            }
        }
    }

    private static boolean matches(String name, String description, String q) {
        return name.toLowerCase(Locale.ROOT).contains(q) || description.toLowerCase(Locale.ROOT).contains(q);
    }

    private void add(int[] y, Kind kind, Object a, Object b, int h) {
        rows.add(new Row(kind, a, b, y[0], h));
        y[0] += h + 2;
    }

    private void addConfigurable(int[] y, Configurable c) {
        add(y, Kind.MODULE, c, null, 24);
        if (expanded.contains(c)) {
            addSettings(y, c);
            if (c instanceof Module) {
                add(y, Kind.KEYBIND, c, null, 20);
            }
        }
    }

    private void addSettings(int[] y, Configurable owner) {
        for (Setting s : owner.settings()) {
            if (!visible(s)) {
                continue;
            }
            if (s instanceof BoolSetting) {
                add(y, Kind.BOOL, s, owner, 20);
            } else if (s instanceof NumberSetting) {
                add(y, Kind.NUMBER, s, owner, 28);
            } else if (s instanceof ModeSetting m) {
                add(y, Kind.MODE, m, owner, 20);
                if (m == dropdown) {
                    for (int i = 0; i < m.options().size(); i++) {
                        add(y, Kind.OPTION, m, i, 18);
                    }
                }
            } else if (s instanceof BlockListSetting) {
                add(y, Kind.BLOCKS, s, owner, 22);
            } else if (s instanceof TextSetting) {
                add(y, Kind.TEXT, s, owner, 20);
            } else {
                add(y, Kind.INFO, s.name() + ": " + s.serialize(), null, 16);
            }
        }
    }

    private void buildConfig(int[] y) {
        add(y, Kind.HEADER, "Profiles (active: " + profiles.active() + ")", null, 18);
        for (String name : profiles.list()) {
            add(y, Kind.PROFILE, name, null, 24);
        }
        add(y, Kind.HEADER, "Create, import and export", null, 18);
        add(y, Kind.NEWPROFILE, null, null, 22);
        add(y, Kind.BUTTON, "Save current settings to active profile", (Runnable) () -> {
            try {
                profiles.saveActive();
                say("Saved profile " + profiles.active());
            } catch (IOException e) {
                say("Could not save: " + e.getMessage());
            }
        }, 22);
        add(y, Kind.BUTTON, ModuleProfiler.enabled() ? "Profiler: ON (click to stop)" : "Profiler: OFF (click to measure module cost)",
                (Runnable) () -> {
                    ModuleProfiler.setEnabled(!ModuleProfiler.enabled());
                    dirty = true;
                }, 22);
        if (ModuleProfiler.enabled()) {
            add(y, Kind.INFO, "Enable modules, play a bit, reopen this tab. ms per frame (render) / per tick:", null, 16);
            var top = ModuleProfiler.top(8);
            if (top.isEmpty()) {
                add(y, Kind.INFO, "Nothing measured yet.", null, 16);
            }
            for (var e : top) {
                add(y, Kind.INFO, String.format(Locale.ROOT, "%-18s render %.3f ms   tick %.3f ms", e.name(),
                        e.renderMs(), e.tickMs()), null, 14);
            }
        }
        add(y, Kind.BUTTON, "Clear every module keybind", (Runnable) () -> {
            for (Module m : manager.modules()) {
                m.setKeybind(-1);
            }
            say("All keybinds cleared");
        }, 22);
        add(y, Kind.BUTTON, "Export active settings to clipboard (JSON)", (Runnable) () -> {
            String json = profiles.exportCurrent();
            Minecraft.getInstance().keyboardHandler.setClipboard(json);
            say("Copied " + json.length() + " characters to the clipboard");
        }, 22);
        add(y, Kind.BUTTON, "Import from clipboard as the profile name above", (Runnable) this::importClipboard, 22);
        add(y, Kind.INFO, "Profile files are plain JSON in config/vexel/profiles/ and can be shared.", null, 16);
    }

    private void importClipboard() {
        String name = newProfile.length() == 0 ? "imported" : newProfile.toString();
        try {
            profiles.importAs(name, Minecraft.getInstance().keyboardHandler.getClipboard());
            say("Imported and applied profile " + name);
            dirty = true;
        } catch (Json.JsonException e) {
            say("Clipboard is not a valid Vexel config: " + e.getMessage());
        } catch (IOException e) {
            say("Could not write the profile: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            say(e.getMessage());
        }
    }

    private void profileAction(String action, String name) {
        try {
            switch (action) {
                case "load" -> {
                    ConfigStore.Result result = profiles.load(name);
                    say(switch (result) {
                        case LOADED -> "Loaded profile " + name;
                        case RESTORED_FROM_BACKUP -> "Profile " + name + " was damaged; restored from backup";
                        case MISSING -> "Profile " + name + " no longer exists";
                        case CORRUPT -> "Profile " + name + " is damaged and has no backup; nothing changed";
                    });
                }
                case "save" -> {
                    profiles.save(name);
                    say("Saved current settings as " + name);
                }
                case "delete" -> say(profiles.delete(name) ? "Deleted " + name : "Nothing to delete");
                default -> { }
            }
        } catch (IOException | IllegalArgumentException e) {
            say(e.getMessage() == null ? "Failed" : e.getMessage());
        }
        dirty = true;
    }

    private void say(String message) {
        status = message;
        statusUntil = System.currentTimeMillis() + 4000;
    }

    private void openEditor() {
        Minecraft.getInstance().setScreen(new HudEditorScreen(hud, this, onSave));
    }

    // ---------------------------------------------------------------- geometry

    private int winX() {
        return gui.x;
    }

    private int winY() {
        return gui.y + Math.round((1.0f - Anim.easeOut(open)) * 14.0f);
    }

    private int contentX() {
        return winX() + SIDE_W;
    }

    private int contentY() {
        return winY() + HEADER_H;
    }

    private int contentW() {
        return gui.width - SIDE_W;
    }

    private int contentH() {
        return gui.height - HEADER_H;
    }

    private int rowX() {
        return contentX() + PAD;
    }

    private int rowW() {
        return contentW() - PAD * 2 - 6;
    }

    private int rowScreenY(Row r) {
        return contentY() + 4 + r.y() - Math.round(scroll);
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - (contentH() - 8));
    }

    // ---------------------------------------------------------------- drawing helpers

    private float alpha() {
        return Anim.easeOut(open);
    }

    private int c(int argb) {
        return ThemeColors.withAlpha(argb, alpha());
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        if (alpha() > 0.08f) {
            g.drawString(font, s, x, y, c(color), false);
        }
    }

    private String clip(String s, int maxWidth) {
        if (font.width(s) <= maxWidth) {
            return s;
        }
        String cut = s;
        while (cut.length() > 1 && font.width(cut + "..") > maxWidth) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut + "..";
    }

    private static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + w, y + h - 1, color);
    }

    private float anim(Object key, boolean target, float dt) {
        float current = anims.getOrDefault(key, target ? 1.0f : 0.0f);
        float next = Anim.approach(current, target ? 1.0f : 0.0f, 16.0f, dt);
        anims.put(key, next);
        return next;
    }

    private void switchWidget(GuiGraphics g, int x, int y, float on, int accent) {
        pill(g, x, y, 26, 12, c(ThemeColors.lerp(OFF, accent, on)));
        int knob = x + 2 + Math.round(on * 14.0f);
        pill(g, knob, y + 2, 8, 8, c(0xFFFFFFFF));
    }

    // ---------------------------------------------------------------- render

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, ThemeColors.withAlpha(0x88000000, alpha()));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        open = Anim.approach(open, closing ? 0.0f : 1.0f, 14.0f, dt);
        if (closing && open <= 0.01f) {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        gui.clamp(width, height);
        if (ModuleProfiler.enabled() && tabs.get(tabIndex).config() && System.currentTimeMillis() - profilerRefresh > 500) {
            profilerRefresh = System.currentTimeMillis();
            dirty = true;
        }
        if (updaterSeen != Updater.stamp()) {
            updaterSeen = Updater.stamp();
            dirty = true;
        }
        if (dirty) {
            rebuild();
        }
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll()));
        scroll = Anim.approach(scroll, scrollTarget, 20.0f, dt);

        renderBackground(g, mouseX, mouseY, partialTick);
        ThemeColors theme = style.themeColors();
        long time = System.currentTimeMillis();
        int accent = theme.accent(time);
        int x = winX();
        int y = winY();
        int w = gui.width;
        int h = gui.height;

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, c(0xFF000000));
        g.fill(x, y, x + w, y + h, c(BG));
        g.fill(x, y, x + w, y + HEADER_H, c(HEADER));
        for (int sx = 0; sx < w; sx += 6) {
            g.fill(x + sx, y + HEADER_H - 1, Math.min(x + w, x + sx + 6), y + HEADER_H, c(theme.color(sx / (double) w, time)));
        }
        g.fill(x, y + HEADER_H, x + SIDE_W, y + h, c(SIDE));

        drawTitle(g, theme, time, x + PAD, y + 10);
        drawSearch(g, x + w - 168, y + 6, 160, 16, mouseX, mouseY, time);
        drawTabs(g, x, y + HEADER_H + 4, mouseX, mouseY, accent);

        int cx = contentX();
        int cy = contentY();
        g.enableScissor(cx, cy, cx + contentW(), cy + contentH());
        for (Row r : rows) {
            int ry = rowScreenY(r);
            if (ry + r.h() < cy || ry > cy + contentH()) {
                continue;
            }
            drawRow(g, r, ry, mouseX, mouseY, dt, accent);
        }
        g.disableScissor();
        drawScrollbar(g, accent);
        drawFooter(g, x, y, w, h);
    }

    private void drawTitle(GuiGraphics g, ThemeColors theme, long time, int x, int y) {
        String title = "VEXEL";
        int cursor = x;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            text(g, ch, cursor, y, theme.color(i / 5.0, time));
            cursor += font.width(ch) + 1;
        }
        text(g, Updater.current(), cursor + 4, y, DIM);
    }

    private void drawSearch(GuiGraphics g, int x, int y, int w, int h, int mx, int my, long time) {
        boolean active = focus == Focus.SEARCH;
        g.fill(x, y, x + w, y + h, c(active ? 0xFF22222B : 0xFF1A1A21));
        String shown = query.length() == 0 ? "Search modules..." : query.toString();
        int color = query.length() == 0 ? DIM : TEXT;
        text(g, clip(shown, w - 12), x + 5, y + 4, color);
        if (active && (time / 500) % 2 == 0 && query.length() > 0) {
            int cx = x + 5 + font.width(clip(shown, w - 12));
            g.fill(cx, y + 3, cx + 1, y + h - 3, c(0xFFFFFFFF));
        }
    }

    private int tabH() {
        int room = gui.height - HEADER_H - 8;
        return Math.max(18, Math.min(TAB_MAX_H, room / Math.max(1, tabs.size())));
    }

    private void drawTabs(GuiGraphics g, int x, int top, int mx, int my, int accent) {
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);
            int ty = top + i * tabH();
            boolean selected = i == tabIndex && query.length() == 0;
            boolean hot = mx >= x && mx < x + SIDE_W && my >= ty && my < ty + tabH();
            if (selected || hot) {
                g.fill(x + 4, ty + 1, x + SIDE_W - 4, ty + tabH() - 1, c(selected ? ROW_HOT : ROW));
            }
            if (selected) {
                g.fill(x + 4, ty + 3, x + 6, ty + tabH() - 3, c(accent));
            }
            if (open > 0.9f) {
                g.renderItem(tab.icon(), x + 10, ty + 6);
            }
            text(g, tab.name(), x + 32, ty + 10, selected ? TEXT : DIM);
        }
    }

    private void drawFooter(GuiGraphics g, int x, int y, int w, int h) {
        text(g, "Profile: " + profiles.active(), x + PAD, y + h - 14, DIM);
        for (int i = 0; i < 3; i++) {
            int o = 3 + i * 3;
            g.fill(x + w - o - 1, y + h - 3, x + w - 3, y + h - 2, c(DIM));
            g.fill(x + w - 3, y + h - o - 1, x + w - 2, y + h - 3, c(DIM));
        }
        if (System.currentTimeMillis() < statusUntil) {
            String msg = clip(status, contentW() - 40);
            int tw = font.width(msg);
            int bx = contentX() + (contentW() - tw) / 2;
            int by = y + h - 24;
            g.fill(bx - 6, by - 3, bx + tw + 6, by + 12, c(0xF0000000));
            text(g, msg, bx, by, TEXT);
        }
    }

    private void drawScrollbar(GuiGraphics g, int accent) {
        int max = maxScroll();
        if (max <= 0) {
            return;
        }
        int trackX = contentX() + contentW() - 5;
        int trackY = contentY() + 4;
        int trackH = contentH() - 8;
        g.fill(trackX, trackY, trackX + 3, trackY + trackH, c(0xFF18181E));
        int thumbH = Math.max(18, trackH * trackH / Math.max(trackH, contentHeight));
        int thumbY = trackY + Math.round((trackH - thumbH) * (scroll / max));
        g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, c(accent));
    }

    private void drawRow(GuiGraphics g, Row r, int ry, int mx, int my, float dt, int accent) {
        int rx = rowX();
        int rw = rowW();
        boolean hot = mx >= rx && mx < rx + rw && my >= ry && my < ry + r.h()
                && my >= contentY() && my < contentY() + contentH();
        switch (r.kind()) {
            case HEADER -> text(g, (String) r.a(), rx, ry + 5, accent);
            case INFO -> text(g, clip((String) r.a(), rw), rx, ry + 4, DIM);
            case MODULE -> drawModule(g, (Configurable) r.a(), rx, ry, rw, hot, dt, accent);
            case STYLE -> {
                g.fill(rx, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, "HUD Style", rx + 8, ry + 8, TEXT);
                text(g, "theme, font, watermark", rx + 70, ry + 8, DIM);
                text(g, expanded.contains(r.a()) ? "v" : ">", rx + rw - 14, ry + 8, DIM);
            }
            case BOOL -> {
                BoolSetting s = (BoolSetting) r.a();
                g.fill(rx + 6, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, s.name(), rx + 14, ry + 6, TEXT);
                switchWidget(g, rx + rw - 34, ry + 4, anim(s, s.get(), dt), accent);
            }
            case NUMBER -> drawNumber(g, (NumberSetting) r.a(), rx, ry, rw, hot, accent);
            case MODE -> {
                ModeSetting s = (ModeSetting) r.a();
                g.fill(rx + 6, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, s.name(), rx + 14, ry + 6, TEXT);
                String value = s.get() + (s == dropdown ? "  ^" : "  v");
                text(g, value, rx + rw - 8 - font.width(value), ry + 6, accent);
            }
            case OPTION -> {
                ModeSetting s = (ModeSetting) r.a();
                int i = (Integer) r.b();
                boolean current = s.index() == i;
                g.fill(rx + 18, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : 0xFF16161C));
                text(g, s.options().get(i), rx + 26, ry + 5, current ? accent : DIM);
            }
            case BLOCKS -> {
                BlockListSetting s = (BlockListSetting) r.a();
                g.fill(rx + 6, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, s.name() + "  (" + s.size() + " selected)", rx + 14, ry + 7, TEXT);
                String label = "Choose...";
                text(g, label, rx + rw - 8 - font.width(label), ry + 7, accent);
            }
            case TEXT -> {
                TextSetting s = (TextSetting) r.a();
                boolean active = editing == s;
                g.fill(rx + 6, ry, rx + rw, ry + r.h(), c(active ? 0xFF22222B : ROW));
                text(g, s.name(), rx + 14, ry + 6, TEXT);
                int boxW = Math.max(60, rw / 2);
                String value = s.get() + (active && (System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "");
                String shown = clip(value, boxW - 10);
                g.fill(rx + rw - boxW - 4, ry + 3, rx + rw - 4, ry + r.h() - 3, c(0xFF101015));
                text(g, shown, rx + rw - boxW, ry + 6, active ? TEXT : DIM);
            }
            case KEYBIND -> {
                Configurable owner = (Configurable) r.a();
                g.fill(rx + 6, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, "Keybind", rx + 14, ry + 6, TEXT);
                String value = bindTarget == owner ? "press a key (Esc cancel, Del clear)" : KeyNames.name(owner.keybind());
                text(g, value, rx + rw - 8 - font.width(value), ry + 6, bindTarget == owner ? accent : DIM);
            }
            case BUTTON -> {
                g.fill(rx, ry, rx + rw, ry + r.h(), c(hot ? ROW_HOT : ROW));
                text(g, (String) r.a(), rx + 10, ry + 7, TEXT);
            }
            case PROFILE -> {
                String name = (String) r.a();
                boolean active = name.equals(profiles.active());
                g.fill(rx, ry, rx + rw, ry + r.h(), c(ROW));
                if (active) {
                    g.fill(rx, ry, rx + 2, ry + r.h(), c(accent));
                }
                text(g, name, rx + 10, ry + 8, active ? accent : TEXT);
                miniButton(g, rx + rw - 126, ry + 4, 38, "Load", mx, my);
                miniButton(g, rx + rw - 84, ry + 4, 38, "Save", mx, my);
                miniButton(g, rx + rw - 42, ry + 4, 38, "Del", mx, my);
            }
            case NEWPROFILE -> {
                boolean active = focus == Focus.NEWPROFILE;
                g.fill(rx, ry, rx + rw, ry + r.h(), c(active ? 0xFF22222B : ROW));
                String shown = newProfile.length() == 0 && !active ? "new profile name..." : newProfile.toString()
                        + (active && (System.currentTimeMillis() / 500) % 2 == 0 ? "|" : "");
                text(g, shown, rx + 10, ry + 7, newProfile.length() == 0 ? DIM : TEXT);
                miniButton(g, rx + rw - 60, ry + 3, 56, "Create", mx, my);
            }
            default -> { }
        }
    }

    private void miniButton(GuiGraphics g, int x, int y, int w, String label, int mx, int my) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + 16;
        g.fill(x, y, x + w, y + 16, c(hot ? 0xFF33333F : 0xFF22222B));
        text(g, label, x + (w - font.width(label)) / 2, y + 4, TEXT);
    }

    private void drawModule(GuiGraphics g, Configurable item, int rx, int ry, int rw, boolean hot, float dt, int accent) {
        g.fill(rx, ry, rx + rw, ry + 24, c(hot ? ROW_HOT : ROW));
        float on = anim(item, item.isEnabled(), dt);
        if (on > 0.01f) {
            g.fill(rx, ry, rx + 2, ry + 24, c(ThemeColors.withAlpha(accent, on)));
        }
        text(g, item.name(), rx + 8, ry + 8, ThemeColors.lerp(0xFFB5B5C0, 0xFFFFFFFF, on));
        String description = item instanceof Module m ? m.description() : ((HudElement) item).description();
        int nameW = font.width(item.name());
        int room = rw - nameW - 8 - 20 - 80;
        if (room > 40) {
            text(g, clip(description, room), rx + 8 + nameW + 10, ry + 8, 0xFF5E5E6A);
        }
        if (item.keybind() >= 0) {
            String key = "[" + KeyNames.name(item.keybind()) + "]";
            text(g, key, rx + rw - 76 - font.width(key), ry + 8, DIM);
        }
        boolean hasSettings = item.settings().stream().anyMatch(ClickGuiScreen::visible) || item instanceof Module;
        if (hasSettings) {
            text(g, expanded.contains(item) ? "v" : ">", rx + rw - 66, ry + 8, DIM);
        }
        switchWidget(g, rx + rw - 36, ry + 6, on, accent);
    }

    private void drawNumber(GuiGraphics g, NumberSetting s, int rx, int ry, int rw, boolean hot, int accent) {
        g.fill(rx + 6, ry, rx + rw, ry + 28, c(hot ? ROW_HOT : ROW));
        text(g, s.name(), rx + 14, ry + 4, TEXT);
        String value = s.display();
        text(g, value, rx + rw - 8 - font.width(value), ry + 4, accent);
        int tx = rx + 14;
        int tw = rw - 28;
        g.fill(tx, ry + 18, tx + tw, ry + 22, c(OFF));
        int filled = (int) Math.round(tw * s.fraction());
        g.fill(tx, ry + 18, tx + filled, ry + 22, c(accent));
        g.fill(tx + filled - 1, ry + 15, tx + filled + 2, ry + 25, c(0xFFFFFFFF));
    }

    // ---------------------------------------------------------------- input

    private int tabAt(double mx, double my) {
        int top = winY() + HEADER_H + 4;
        if (mx < winX() || mx >= winX() + SIDE_W || my < top) {
            return -1;
        }
        int i = (int) ((my - top) / tabH());
        return i >= 0 && i < tabs.size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing || open < 0.9f) {
            return true;
        }
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        int x = winX();
        int y = winY();
        dragLastX = mx;
        dragLastY = my;
        endTyping();

        if (mx < x || mx >= x + gui.width || my < y || my >= y + gui.height) {
            return super.mouseClicked(event, doubleClick);
        }
        if (mx >= x + gui.width - 14 && my >= y + gui.height - 14) {
            drag = Drag.RESIZE;
            return true;
        }
        if (my < y + HEADER_H) {
            if (mx >= x + gui.width - 168 && mx < x + gui.width - 8) {
                focus = Focus.SEARCH;
            } else {
                drag = Drag.MOVE;
            }
            return true;
        }
        int tab = tabAt(mx, my);
        if (tab >= 0) {
            selectTab(tab);
            return true;
        }
        if (mx >= contentX() && my >= contentY()) {
            if (maxScroll() > 0 && mx >= contentX() + contentW() - 9) {
                drag = Drag.SCROLLBAR;
                scrollFromMouse(my);
                return true;
            }
            for (Row r : rows) {
                int ry = rowScreenY(r);
                if (my >= ry && my < ry + r.h() && mx >= rowX() && mx < rowX() + rowW()) {
                    clickRow(r, mx, my, ry, button);
                    return true;
                }
            }
        }
        return true;
    }

    private void selectTab(int index) {
        tabIndex = index;
        gui.tab = tabs.get(index).name();
        query.setLength(0);
        dropdown = null;
        scroll = 0;
        scrollTarget = 0;
        dirty = true;
    }

    private void endTyping() {
        editing = null;
        focus = Focus.SEARCH;
        bindTarget = null;
    }

    private void clickRow(Row r, double mx, double my, int ry, int button) {
        int rx = rowX();
        int rw = rowW();
        switch (r.kind()) {
            case MODULE -> {
                Configurable item = (Configurable) r.a();
                boolean onChevron = mx >= rx + rw - 72 && mx < rx + rw - 44;
                if (button == 1 || onChevron) {
                    toggleExpanded(item);
                } else if (button == 0) {
                    item.setEnabled(!item.isEnabled());
                }
            }
            case STYLE -> toggleExpanded(r.a());
            case BOOL -> {
                BoolSetting s = (BoolSetting) r.a();
                s.set(!s.get());
            }
            case NUMBER -> {
                dragSetting = (NumberSetting) r.a();
                dragX0 = rx + 14;
                dragW = rw - 28;
                drag = Drag.SLIDER;
                sliderTo(mx);
            }
            case MODE -> {
                ModeSetting s = (ModeSetting) r.a();
                if (button == 1) {
                    s.cycle(1);
                } else {
                    dropdown = dropdown == s ? null : s;
                    dirty = true;
                }
            }
            case OPTION -> {
                ((ModeSetting) r.a()).setIndex((Integer) r.b());
                dropdown = null;
                dirty = true;
            }
            case BLOCKS -> Minecraft.getInstance().setScreen(
                    new BlockPickerScreen((BlockListSetting) r.a(), ((Configurable) r.b()).name(), this));
            case TEXT -> {
                editing = (TextSetting) r.a();
                focus = Focus.TEXT;
            }
            case KEYBIND -> bindTarget = (Configurable) r.a();
            case BUTTON -> ((Runnable) r.b()).run();
            case PROFILE -> {
                String name = (String) r.a();
                if (mx >= rx + rw - 126 && mx < rx + rw - 88) {
                    profileAction("load", name);
                } else if (mx >= rx + rw - 84 && mx < rx + rw - 46) {
                    profileAction("save", name);
                } else if (mx >= rx + rw - 42 && mx < rx + rw - 4) {
                    profileAction("delete", name);
                }
            }
            case NEWPROFILE -> {
                if (mx >= rx + rw - 60) {
                    profileAction("save", newProfile.toString());
                    newProfile.setLength(0);
                } else {
                    focus = Focus.NEWPROFILE;
                }
            }
            default -> { }
        }
    }

    private void toggleExpanded(Object key) {
        if (!expanded.remove(key)) {
            expanded.add(key);
        }
        dropdown = null;
        dirty = true;
    }

    private void sliderTo(double mx) {
        if (dragSetting != null && dragW > 0) {
            dragSetting.setFraction((mx - dragX0) / dragW);
        }
    }

    private void scrollFromMouse(double my) {
        int trackY = contentY() + 4;
        int trackH = contentH() - 8;
        double f = (my - trackY) / Math.max(1, trackH);
        scrollTarget = (float) (Math.max(0.0, Math.min(1.0, f)) * maxScroll());
        scroll = scrollTarget;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        double mx = event.x();
        double my = event.y();
        switch (drag) {
            case MOVE -> {
                gui.x += (int) Math.round(mx - dragLastX);
                gui.y += (int) Math.round(my - dragLastY);
                dragLastX = mx;
                dragLastY = my;
            }
            case RESIZE -> {
                gui.width = (int) Math.round(mx - gui.x + 4);
                gui.height = (int) Math.round(my - gui.y + 4);
                dirty = true;
            }
            case SLIDER -> sliderTo(mx);
            case SCROLLBAR -> scrollFromMouse(my);
            default -> {
                return super.mouseDragged(event, dx, dy);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        drag = Drag.NONE;
        dragSetting = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget - (float) scrollY * 30.0f));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (cp < 32 || cp == 127) {
            return false;
        }
        String ch = new String(Character.toChars(cp));
        if (editing != null) {
            editing.set(editing.get() + ch);
        } else if (focus == Focus.NEWPROFILE) {
            if (newProfile.length() < 32 && ch.matches("[A-Za-z0-9_-]")) {
                newProfile.append(ch);
            }
        } else if (query.length() < 24) {
            query.append(ch);
            scroll = 0;
            scrollTarget = 0;
            dirty = true;
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (bindTarget != null) {
            if (key == KeyNames.KEY_ESCAPE) {
                bindTarget = null;
            } else {
                if (KeyNames.isReserved(key)) {
                    say(KeyNames.name(key) + " is reserved and cannot be bound");
                } else {
                    bindTarget.setKeybind(key == KeyNames.KEY_BACKSPACE || key == KeyNames.KEY_DELETE ? -1 : key);
                }
                bindTarget = null;
            }
            return true;
        }
        if (editing != null || focus == Focus.NEWPROFILE) {
            if (key == KeyNames.KEY_ESCAPE || key == 257) {
                editing = null;
                focus = Focus.SEARCH;
            } else if (key == KeyNames.KEY_BACKSPACE) {
                if (editing != null && !editing.get().isEmpty()) {
                    editing.set(editing.get().substring(0, editing.get().length() - 1));
                } else if (focus == Focus.NEWPROFILE && newProfile.length() > 0) {
                    newProfile.setLength(newProfile.length() - 1);
                }
            }
            return true;
        }
        if (key == KeyNames.KEY_ESCAPE) {
            if (query.length() > 0) {
                query.setLength(0);
                dirty = true;
            } else {
                onClose();
            }
            return true;
        }
        if (key == 344) {
            onClose();
            return true;
        }
        if (key == KeyNames.KEY_BACKSPACE && query.length() > 0) {
            query.setLength(query.length() - 1);
            dirty = true;
            return true;
        }
        if (key == 266 || key == 264) {
            scrollTarget = Math.min(maxScroll(), scrollTarget + (key == 266 ? contentH() * 0.8f : 40));
            return true;
        }
        if (key == 267 || key == 265) {
            scrollTarget = Math.max(0, scrollTarget - (key == 267 ? contentH() * 0.8f : 40));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Starts the closing animation; the screen is removed when it has faded out. */
    @Override
    public void onClose() {
        closing = true;
    }

    @Override
    public void removed() {
        try {
            gui.save(guiFile);
        } catch (IOException ignored) {
            // the window just opens at the default place next time
        }
        onSave.run();
    }
}
