package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.client.hooks.ClickStats;
import dev.xlays.vexel.module.Anim;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Compass;
import dev.xlays.vexel.module.ThemeColors;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** The built-in HUD elements. Each one is a small class that only produces text lines. */
public final class HudElements {
    private HudElements() {
    }

    public static List<HudElement> createAll(ModuleManager manager, HudStyle style, String version) {
        Notifications notifications = new Notifications();
        manager.addToggleListener(notifications::push);
        return List.of(
                new Watermark(style, version),
                new FpsCounter(),
                new SpeedMeter(),
                new Clock(),
                new LastDeath(),
                new ActiveModules(manager, style),
                new Coordinates(),
                new Direction(),
                new BiomeName(),
                new ServerInfo(),
                new Ping(),
                new TargetInfo(),
                new PotionEffects(),
                new ArmorStatus(),
                new InventoryViewer(),
                new Keystrokes(),
                new CpsCounter(),
                new ReachDisplay(),
                new WorldTime(),
                new ItemCounter(),
                new DurabilityHud(),
                notifications);
    }

    static final class Watermark extends HudElement {
        private final HudStyle style;
        private final String version;

        Watermark(HudStyle style, String version) {
            super("Watermark", "Client name (text is set in HUD Style).", Anchor.TOP_LEFT, true);
            this.style = style;
            this.version = version;
        }

        @Override
        public List<String> lines(Minecraft mc) {
            String text = style.watermark.get();
            if (text.isBlank()) {
                return List.of();
            }
            return List.of(style.watermarkVersion.get() ? text + " " + version : text);
        }
    }

    static final class Coordinates extends HudElement {
        Coordinates() {
            super("Coordinates", "Your XYZ position.", Anchor.BOTTOM_LEFT, true);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return List.of();
            }
            return List.of(String.format(Locale.ROOT, "XYZ %.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ()));
        }
    }

    static final class Direction extends HudElement {
        Direction() {
            super("Direction", "The way you are facing.", Anchor.BOTTOM_LEFT, true);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            return p == null ? List.of() : List.of("Facing " + Compass.direction(p.getYRot()));
        }
    }

    static final class BiomeName extends HudElement {
        BiomeName() {
            super("Biome", "The biome you are standing in.", Anchor.BOTTOM_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            if (mc.player == null || mc.level == null) {
                return List.of();
            }
            return mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                    .map(key -> List.of("Biome " + key.identifier().getPath()))
                    .orElse(List.of());
        }
    }

    static final class ServerInfo extends HudElement {
        ServerInfo() {
            super("Server Info", "Address of the server you are on.", Anchor.BOTTOM_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            ServerData server = mc.getCurrentServer();
            return List.of(server == null ? "Singleplayer" : server.ip);
        }
    }

    static final class Ping extends HudElement {
        Ping() {
            super("Ping", "Your connection latency.", Anchor.BOTTOM_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            if (mc.player == null || mc.getConnection() == null) {
                return List.of();
            }
            UUID id = mc.player.getUUID();
            PlayerInfo info = mc.getConnection().getPlayerInfo(id);
            return info == null ? List.of() : List.of("Ping " + info.getLatency() + " ms");
        }
    }

    static final class TargetInfo extends HudElement {
        TargetInfo() {
            super("Target Info", "Name and health of the entity under your crosshair.", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living) {
                return List.of(String.format(Locale.ROOT, "%s  %.1f / %.1f",
                        living.getName().getString(), living.getHealth(), living.getMaxHealth()));
            }
            return List.of();
        }
    }

    /** Short messages when a module is switched on or off. */
    static final class Notifications extends HudElement {
        private static final long LIFETIME_MS = 3000;
        private static final int MAX_SHOWN = 5;

        private record Entry(String text, long expiresAt) {
        }

        private final Deque<Entry> entries = new ArrayDeque<>();

        Notifications() {
            super("Notifications", "Shows a message when a module is toggled.", Anchor.BOTTOM_RIGHT, true);
        }

        void push(Module module) {
            entries.addLast(new Entry(module.name() + (module.isEnabled() ? " enabled" : " disabled"),
                    System.currentTimeMillis() + LIFETIME_MS));
            while (entries.size() > MAX_SHOWN) {
                entries.removeFirst();
            }
        }

        @Override
        public List<String> lines(Minecraft mc) {
            long now = System.currentTimeMillis();
            entries.removeIf(e -> e.expiresAt() <= now);
            List<String> out = new ArrayList<>();
            for (Entry entry : entries) {
                out.add(entry.text());
            }
            return out;
        }
    }

    static final class FpsCounter extends HudElement {
        FpsCounter() {
            super("FPS", "Frames per second.", Anchor.TOP_LEFT, true);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of("FPS " + mc.getFps());
        }
    }

    static final class PotionEffects extends HudElement {
        PotionEffects() {
            super("Potion Effects", "Active effects with time left.", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return List.of();
            }
            List<String> out = new ArrayList<>();
            for (MobEffectInstance effect : p.getActiveEffects()) {
                String name = effect.getEffect().value().getDisplayName().getString();
                String time;
                if (effect.isInfiniteDuration()) {
                    time = "inf";
                } else {
                    int seconds = effect.getDuration() / 20;
                    time = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
                }
                out.add(name + " " + (effect.getAmplifier() + 1) + "  " + time);
            }
            return out;
        }
    }

    /** Worn armor with durability bars, in a column on the right edge. */
    static final class ArmorStatus extends HudElement {
        private static final EquipmentSlot[] PARTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };

        ArmorStatus() {
            super("Armor Status", "Worn armor with durability.", Anchor.TOP_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of();
        }

        @Override
        public boolean isBlock() {
            return true;
        }

        @Override
        public int blockWidth(Minecraft mc, HudStyle style) {
            return 18;
        }

        @Override
        public int blockHeight(Minecraft mc, HudStyle style) {
            return 72;
        }

        @Override
        public void drawBlock(GuiGraphics graphics, Minecraft mc, HudStyle style, int bx, int by, float dt) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return;
            }
            int x = bx;
            int y = by;
            for (EquipmentSlot part : PARTS) {
                ItemStack stack = p.getItemBySlot(part);
                if (!stack.isEmpty()) {
                    graphics.renderItem(stack, x, y);
                    graphics.renderItemDecorations(mc.font, stack, x, y);
                }
                y += 18;
            }
        }
    }

    /** Your 27 main-inventory slots under the top edge. Drawing items every frame costs FPS, so it is off by default. */
    static final class InventoryViewer extends HudElement {
        InventoryViewer() {
            super("Inventory Viewer", "Shows your main inventory on screen.", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of();
        }

        @Override
        public boolean isBlock() {
            return true;
        }

        @Override
        public int blockWidth(Minecraft mc, HudStyle style) {
            return 166;
        }

        @Override
        public int blockHeight(Minecraft mc, HudStyle style) {
            return 58;
        }

        @Override
        public void drawBlock(GuiGraphics graphics, Minecraft mc, HudStyle style, int bx, int by, float dt) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return;
            }
            int left = bx + 2;
            int top = by + 2;
            graphics.fill(left - 2, top - 2, left + 164, top + 56, 0x90000000);
            for (int i = 0; i < 27; i++) {
                ItemStack stack = p.getInventory().getItem(9 + i);
                if (stack.isEmpty()) {
                    continue;
                }
                int x = left + (i % 9) * 18;
                int y = top + (i / 9) * 18;
                graphics.renderItem(stack, x, y);
                graphics.renderItemDecorations(mc.font, stack, x, y);
            }
        }
    }

    static final class SpeedMeter extends HudElement {
        private Vec3 last;
        private long lastNanos;

        SpeedMeter() {
            super("Speed", "Your horizontal speed in blocks per second.", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                last = null;
                return List.of();
            }
            Vec3 now = p.position();
            long t = System.nanoTime();
            double perSecond = 0.0;
            if (last != null && t > lastNanos) {
                perSecond = Math.hypot(now.x - last.x, now.z - last.z) / ((t - lastNanos) / 1.0e9);
            }
            last = now;
            lastNanos = t;
            return List.of(String.format(Locale.ROOT, "Speed %.2f b/s", perSecond));
        }
    }

    static final class Clock extends HudElement {
        private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

        Clock() {
            super("Clock", "Your computer's time.", Anchor.BOTTOM_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of(LocalTime.now().format(FORMAT));
        }
    }

    /** Remembers where you last died so you can find your items. */
    static final class LastDeath extends HudElement {
        private Vec3 where;
        private boolean wasDead;

        LastDeath() {
            super("Last Death", "Coordinates of your last death.", Anchor.BOTTOM_LEFT, true);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return where == null ? List.of() : List.of(format());
            }
            boolean dead = p.isDeadOrDying();
            if (dead && !wasDead) {
                where = p.position();
            }
            wasDead = dead;
            return where == null ? List.of() : List.of(format());
        }

        private String format() {
            return String.format(Locale.ROOT, "Died at %.0f / %.0f / %.0f", where.x, where.y, where.z);
        }
    }

    /** The enabled-module list: entries slide in and out, sorted by rendered width, widest first. */
    static final class ActiveModules extends HudElement {
        private static final class Entry {
            final Module module;
            int width;
            float progress;
            float y;
            float targetY;
            Entry(Module module) {
                this.module = module;
            }
        }

        private final ModuleManager manager;
        private final HudStyle style;
        private final BoolSetting skipRender = add(new BoolSetting("Hide Render Modules", false));
        private final List<Entry> entries = new ArrayList<>();
        private int visibleRows;
        private int maxWidth = 40;

        ActiveModules(ModuleManager manager, HudStyle style) {
            super("Active Modules", "Animated list of enabled modules.", Anchor.TOP_RIGHT, true);
            this.manager = manager;
            this.style = style;
            for (Module module : manager.modules()) {
                entries.add(new Entry(module));
            }
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of();
        }

        @Override
        public boolean isBlock() {
            return true;
        }

        private boolean shown(Entry e) {
            return e.module.isEnabled() && !(skipRender.get() && e.module.category() == Category.RENDER);
        }

        /** Re-measures and re-sorts about ten times a second (called through the size queries). */
        private void resort(Minecraft mc) {
            int rows = 0;
            int widest = 40;
            for (Entry e : entries) {
                e.width = HudText.width(mc.font, e.module.name());
                if (shown(e) || e.progress > 0.01f) {
                    widest = Math.max(widest, e.width);
                }
            }
            entries.sort(Comparator.comparingInt((Entry e) -> e.width).reversed());
            for (Entry e : entries) {
                if (shown(e)) {
                    rows++;
                }
            }
            visibleRows = rows;
            maxWidth = widest + 6;
        }

        @Override
        public int blockWidth(Minecraft mc, HudStyle s) {
            resort(mc);
            return visibleRows == 0 ? 0 : maxWidth;
        }

        @Override
        public int blockHeight(Minecraft mc, HudStyle s) {
            return visibleRows == 0 ? 0 : visibleRows * (mc.font.lineHeight + 2);
        }

        @Override
        public void drawBlock(GuiGraphics graphics, Minecraft mc, HudStyle s, int bx, int by, float dt) {
            int rowH = mc.font.lineHeight + 2;
            float rate = (float) s.animSpeed.get();
            ThemeColors theme = s.themeColors();
            long now = System.currentTimeMillis();
            boolean shadow = s.shadow.get();
            String colorMode = s.textColor.get();
            String backgroundMode = s.background.get();
            int row = 0;
            for (Entry e : entries) {
                boolean on = shown(e);
                e.progress = Anim.approach(e.progress, on ? 1.0f : 0.0f, rate, dt);
                if (on) {
                    e.targetY = row * rowH;
                    row++;
                }
                if (e.progress <= 0.0f && !on) {
                    e.y = e.targetY;
                    continue;
                }
                e.y = e.progress < 0.05f ? e.targetY : Anim.approach(e.y, e.targetY, rate, dt);
                float eased = Anim.easeOut(e.progress);
                int slide = Math.round((1.0f - eased) * (e.width + 10));
                int right = bx + maxWidth;
                int x = right - e.width - 3 + slide;
                int y = by + Math.round(e.y);
                double t = (e.targetY / Math.max(1, rowH)) / 14.0;
                int base = "White".equals(colorMode) ? 0xFFFFFFFF
                        : "Accent".equals(colorMode) ? theme.accent(now) : theme.color(t, now);
                int color = ThemeColors.withAlpha(base, eased);
                if (!"None".equals(backgroundMode)) {
                    int bg = ThemeColors.withAlpha("Solid".equals(backgroundMode) ? 0xE0101014 : 0x78000000, eased);
                    graphics.fill(x - 3, y, right + slide, y + rowH, bg);
                }
                if (s.sideBar.get()) {
                    graphics.fill(right - 1 + slide, y, right + slide, y + rowH, color);
                }
                if (eased > 0.06f) {
                    HudText.draw(graphics, mc.font, e.module.name(), x, y + 1, color, shadow);
                }
            }
        }
    }

    /** WASD, space and both mouse buttons; pressed keys light up. */
    static final class Keystrokes extends HudElement {
        private static final int KEY = 18;
        private final BoolSetting showMouse = add(new BoolSetting("Show Mouse Buttons", true));
        private final float[] glow = new float[7];
        private long lastNanos;

        Keystrokes() {
            super("Keystrokes", "Shows which movement keys and mouse buttons are held.", Anchor.BOTTOM_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of();
        }

        @Override
        public boolean isBlock() {
            return true;
        }

        @Override
        public int blockWidth(Minecraft mc, HudStyle style) {
            return KEY * 3 + 4;
        }

        @Override
        public int blockHeight(Minecraft mc, HudStyle style) {
            return KEY * (showMouse.get() ? 4 : 3) + (showMouse.get() ? 6 : 4);
        }

        @Override
        public void drawBlock(GuiGraphics graphics, Minecraft mc, HudStyle style, int bx, int by, float dt) {
            var o = mc.options;
            boolean[] down = {o.keyUp.isDown(), o.keyLeft.isDown(), o.keyDown.isDown(), o.keyRight.isDown(),
                o.keyJump.isDown(), o.keyAttack.isDown(), o.keyUse.isDown()};
            for (int i = 0; i < glow.length; i++) {
                glow[i] = Anim.approach(glow[i], down[i] ? 1.0f : 0.0f, 25.0f, dt);
            }
            int accent = style.themeColors().accent(System.currentTimeMillis());
            key(graphics, mc, style, "W", bx + KEY + 2, by, KEY, KEY, glow[0], accent);
            key(graphics, mc, style, "A", bx, by + KEY + 2, KEY, KEY, glow[1], accent);
            key(graphics, mc, style, "S", bx + KEY + 2, by + KEY + 2, KEY, KEY, glow[2], accent);
            key(graphics, mc, style, "D", bx + 2 * KEY + 4, by + KEY + 2, KEY, KEY, glow[3], accent);
            key(graphics, mc, style, "Space", bx, by + 2 * KEY + 4, 3 * KEY + 4, 12, glow[4], accent);
            if (showMouse.get()) {
                int y = by + 2 * KEY + 18;
                int half = (3 * KEY + 2) / 2;
                key(graphics, mc, style, ClickStats.LEFT.perSecond(System.currentTimeMillis()) + " L", bx, y, half, KEY, glow[5], accent);
                key(graphics, mc, style, ClickStats.RIGHT.perSecond(System.currentTimeMillis()) + " R", bx + half + 2, y, half + 2, KEY, glow[6], accent);
            }
        }

        private static void key(GuiGraphics g, Minecraft mc, HudStyle style, String label, int x, int y, int w, int h,
                                float lit, int accent) {
            int bg = ThemeColors.lerp(0x90000000, ThemeColors.withAlpha(accent, 0.55), lit);
            g.fill(x, y, x + w, y + h, bg);
            int tw = HudText.width(mc.font, label);
            HudText.draw(g, mc.font, label, x + (w - tw) / 2, y + (h - mc.font.lineHeight) / 2 + 1, 0xFFFFFFFF,
                    style.shadow.get());
        }
    }

    static final class CpsCounter extends HudElement {
        CpsCounter() {
            super("CPS", "Clicks per second (left | right).", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            long now = System.currentTimeMillis();
            return List.of("CPS " + ClickStats.LEFT.perSecond(now) + " | " + ClickStats.RIGHT.perSecond(now));
        }
    }

    /** Distance measurements only: how far away the entity under your crosshair is, and your last hit's distance. */
    static final class ReachDisplay extends HudElement {
        ReachDisplay() {
            super("Reach Display", "Distance to your target and to your last hit (display only).", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return List.of();
            }
            String aim = "-";
            if (mc.hitResult instanceof EntityHitResult hit) {
                aim = String.format(Locale.ROOT, "%.2f", p.getEyePosition().distanceTo(hit.getLocation()));
            }
            double last = ClickStats.lastReach;
            String hitText = last < 0 ? "-" : String.format(Locale.ROOT, "%.2f", last);
            return List.of("Reach " + aim + " | last " + hitText);
        }
    }

    static final class WorldTime extends HudElement {
        WorldTime() {
            super("World Time", "In-game time of day and day count.", Anchor.BOTTOM_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            if (mc.level == null) {
                return List.of();
            }
            long t = mc.level.getDayTime();
            long ticksOfDay = Math.floorMod(t, 24000L);
            long hours = (ticksOfDay / 1000 + 6) % 24;
            long minutes = (ticksOfDay % 1000) * 60 / 1000;
            return List.of(String.format(Locale.ROOT, "World %02d:%02d  day %d", hours, minutes, t / 24000L));
        }
    }

    /** How many of the item in your hand you carry in total. */
    static final class ItemCounter extends HudElement {
        ItemCounter() {
            super("Item Counter", "Total count of the item you are holding.", Anchor.BOTTOM_RIGHT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return List.of();
            }
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
                return List.of();
            }
            int total = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack stack = p.getInventory().getItem(i);
                if (ItemStack.isSameItemSameComponents(held, stack)) {
                    total += stack.getCount();
                }
            }
            return List.of(held.getHoverName().getString() + " x" + total);
        }
    }

    /** Durability of the held item and the worn armor pieces. */
    static final class DurabilityHud extends HudElement {
        private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        private static final String[] LABELS = {"Hand", "Head", "Chest", "Legs", "Feet"};

        DurabilityHud() {
            super("Durability", "Durability left on your held item and armor.", Anchor.TOP_LEFT, false);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return List.of();
            }
            List<String> out = new ArrayList<>(5);
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack stack = p.getItemBySlot(SLOTS[i]);
                if (stack.isDamageableItem()) {
                    int max = stack.getMaxDamage();
                    int left = max - stack.getDamageValue();
                    out.add(String.format(Locale.ROOT, "%s %d/%d (%d%%)", LABELS[i], left, max,
                            Math.round(100.0f * left / Math.max(1, max))));
                }
            }
            return out;
        }
    }
}
