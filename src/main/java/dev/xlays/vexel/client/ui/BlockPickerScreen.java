package dev.xlays.vexel.client.ui;

import dev.xlays.vexel.module.Anim;
import dev.xlays.vexel.module.BlockListSetting;
import dev.xlays.vexel.module.ThemeColors;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** Scrollable list of every block with its icon, name and a switch, plus search and quick filters. */
public final class BlockPickerScreen extends Screen {
    private record Entry(String id, String name, String lowerName, ItemStack icon, boolean ore) {
    }

    private static List<Entry> allEntries;

    private static final int ROW_H = 22;
    private static final String[] FILTERS = {"All", "Selected", "Ores"};

    private final BlockListSetting setting;
    private final Screen parent;
    private final String title;
    private final List<Entry> shown = new ArrayList<>();
    private final StringBuilder query = new StringBuilder();
    private int filter;
    private boolean dirty = true;
    private float scroll;
    private float scrollTarget;
    private boolean draggingBar;
    private int winX;
    private int winY;
    private int winW;
    private int winH;

    public BlockPickerScreen(BlockListSetting setting, String title, Screen parent) {
        super(Component.literal("Choose blocks"));
        this.setting = setting;
        this.title = title;
        this.parent = parent;
    }

    private static List<Entry> entries() {
        if (allEntries == null) {
            List<Entry> list = new ArrayList<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                Item item = block.asItem();
                if (item == Items.AIR) {
                    continue;
                }
                String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
                String name = block.getName().getString();
                boolean ore = path.endsWith("_ore") || path.equals("ancient_debris");
                list.add(new Entry(id, name, name.toLowerCase(Locale.ROOT), new ItemStack(item), ore));
            }
            list.sort(Comparator.comparing(Entry::lowerName));
            allEntries = list;
        }
        return allEntries;
    }

    @Override
    protected void init() {
        winW = Math.min(width - 16, 340);
        winH = Math.min(height - 16, 280);
        winX = (width - winW) / 2;
        winY = (height - winH) / 2;
    }

    private int listY() {
        return winY + 56;
    }

    private int listH() {
        return winH - 56 - 28;
    }

    private void refilter() {
        dirty = false;
        shown.clear();
        String q = query.toString().trim().toLowerCase(Locale.ROOT);
        for (Entry e : entries()) {
            if (filter == 1 && !setting.contains(e.id())) {
                continue;
            }
            if (filter == 2 && !e.ore()) {
                continue;
            }
            if (!q.isEmpty() && !e.lowerName().contains(q) && !e.id().contains(q)) {
                continue;
            }
            shown.add(e);
        }
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll()));
    }

    private int maxScroll() {
        return Math.max(0, shown.size() * ROW_H - listH());
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x99000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        if (dirty) {
            refilter();
        }
        scroll = Anim.approach(scroll, scrollTarget, 22.0f, 0.016f);
        renderBackground(g, mx, my, partialTick);
        int accent = ThemeColors.VEXEL.accent(System.currentTimeMillis());
        g.fill(winX - 1, winY - 1, winX + winW + 1, winY + winH + 1, 0xFF000000);
        g.fill(winX, winY, winX + winW, winY + winH, 0xF0121217);
        g.fill(winX, winY, winX + winW, winY + 24, 0xFF0C0C10);
        g.fill(winX, winY + 23, winX + winW, winY + 24, accent);
        g.drawString(font, title + ": " + setting.size() + " selected", winX + 8, winY + 8, 0xFFFFFFFF, false);

        int sy = winY + 30;
        g.fill(winX + 8, sy, winX + winW - 8, sy + 18, 0xFF1A1A21);
        String q = query.length() == 0 ? "Search blocks..." : query.toString();
        g.drawString(font, q, winX + 13, sy + 5, query.length() == 0 ? 0xFF8E8E9A : 0xFFFFFFFF, false);
        for (int i = 0; i < FILTERS.length; i++) {
            int fx = winX + winW - 8 - (FILTERS.length - i) * 52 + 4;
            boolean on = i == filter;
            g.fill(fx, sy, fx + 48, sy + 18, on ? accent : 0xFF22222B);
            g.drawCenteredString(font, FILTERS[i], fx + 24, sy + 5, on ? 0xFF000000 : 0xFFFFFFFF);
        }
        // the search text sits left of the filter buttons
        int ly = listY();
        g.enableScissor(winX, ly, winX + winW, ly + listH());
        int first = Math.max(0, (int) (scroll / ROW_H));
        for (int i = first; i < shown.size(); i++) {
            int ry = ly + i * ROW_H - Math.round(scroll);
            if (ry > ly + listH()) {
                break;
            }
            Entry e = shown.get(i);
            boolean on = setting.contains(e.id());
            boolean hot = mx >= winX + 8 && mx < winX + winW - 14 && my >= ry && my < ry + ROW_H - 2 && my >= ly && my < ly + listH();
            g.fill(winX + 8, ry, winX + winW - 14, ry + ROW_H - 2, hot ? 0xFF24242D : 0xFF1A1A21);
            g.renderItem(e.icon(), winX + 12, ry + 2);
            g.drawString(font, e.name(), winX + 34, ry + 3, on ? 0xFFFFFFFF : 0xFFB5B5C0, false);
            g.drawString(font, e.id(), winX + 34, ry + 12, 0xFF5E5E6A, false);
            int sx = winX + winW - 14 - 34;
            int color = on ? accent : 0xFF3A3A46;
            g.fill(sx + 1, ry + 5, sx + 25, ry + 17, color);
            g.fill(sx, ry + 6, sx + 26, ry + 16, color);
            int knob = sx + 2 + (on ? 16 : 0);
            g.fill(knob, ry + 7, knob + 8, ry + 15, 0xFFFFFFFF);
        }
        g.disableScissor();
        if (shown.isEmpty()) {
            g.drawCenteredString(font, "No blocks match.", winX + winW / 2, ly + 20, 0xFF8E8E9A);
        }
        int max = maxScroll();
        if (max > 0) {
            int trackX = winX + winW - 8;
            int thumbH = Math.max(18, listH() * listH() / (shown.size() * ROW_H));
            int thumbY = ly + Math.round((listH() - thumbH) * (scroll / max));
            g.fill(trackX, ly, trackX + 3, ly + listH(), 0xFF18181E);
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, accent);
        }
        int by = winY + winH - 22;
        button(g, winX + 8, by, 90, "Clear all", mx, my);
        button(g, winX + 104, by, 110, "Select shown", mx, my);
        button(g, winX + winW - 78, by, 70, "Done", mx, my);
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, int mx, int my) {
        boolean hot = mx >= x && mx < x + w && my >= y && my < y + 18;
        g.fill(x, y, x + w, y + 18, hot ? 0xFF33333F : 0xFF22222B);
        g.drawCenteredString(font, label, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        int sy = winY + 30;
        if (my >= sy && my < sy + 18) {
            for (int i = 0; i < FILTERS.length; i++) {
                int fx = winX + winW - 8 - (FILTERS.length - i) * 52 + 4;
                if (mx >= fx && mx < fx + 48) {
                    filter = i;
                    scroll = 0;
                    scrollTarget = 0;
                    dirty = true;
                    return true;
                }
            }
        }
        int by = winY + winH - 22;
        if (my >= by && my < by + 18) {
            if (mx >= winX + 8 && mx < winX + 98) {
                setting.clear();
                dirty = true;
            } else if (mx >= winX + 104 && mx < winX + 214) {
                for (Entry e : shown) {
                    setting.set(e.id(), true);
                }
            } else if (mx >= winX + winW - 78 && mx < winX + winW - 8) {
                onClose();
            }
            return true;
        }
        int ly = listY();
        if (mx >= winX + winW - 12 && my >= ly && my < ly + listH()) {
            draggingBar = true;
            barTo(my);
            return true;
        }
        if (mx >= winX + 8 && mx < winX + winW - 14 && my >= ly && my < ly + listH()) {
            int index = (int) ((my - ly + scroll) / ROW_H);
            if (index >= 0 && index < shown.size()) {
                setting.toggle(shown.get(index).id());
                if (filter == 1) {
                    dirty = true;
                }
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void barTo(double my) {
        double f = (my - listY()) / Math.max(1, listH());
        scrollTarget = (float) (Math.max(0.0, Math.min(1.0, f)) * maxScroll());
        scroll = scrollTarget;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingBar) {
            barTo(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingBar = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget - (float) sy * ROW_H * 2));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (cp >= 32 && cp != 127 && query.length() < 32) {
            query.append(new String(Character.toChars(cp)));
            scroll = 0;
            scrollTarget = 0;
            dirty = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            onClose();
            return true;
        }
        if (event.key() == 259 && query.length() > 0) {
            query.setLength(query.length() - 1);
            dirty = true;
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

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
