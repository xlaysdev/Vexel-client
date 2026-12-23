package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.Compass;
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

    public static List<HudElement> createAll(ModuleManager manager) {
        Notifications notifications = new Notifications();
        manager.addToggleListener(notifications::push);
        return List.of(
                new Watermark(),
                new FpsCounter(),
                new SpeedMeter(),
                new Clock(),
                new LastDeath(),
                new ActiveModules(manager),
                new Coordinates(),
                new Direction(),
                new BiomeName(),
                new ServerInfo(),
                new Ping(),
                new TargetInfo(),
                new PotionEffects(),
                new ArmorStatus(),
                new InventoryViewer(),
                notifications);
    }

    static final class Watermark extends HudElement {
        Watermark() {
            super("Watermark", "Client name.", Anchor.TOP_LEFT, true);
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return List.of("Vexel");
        }
    }

    static final class ActiveModules extends HudElement {
        private final ModuleManager manager;

        ActiveModules(ModuleManager manager) {
            super("Active Modules", "List of enabled modules.", Anchor.TOP_RIGHT, true);
            this.manager = manager;
        }

        @Override
        public List<String> lines(Minecraft mc) {
            return manager.modules().stream()
                    .filter(Module::isEnabled)
                    .map(Module::name)
                    .sorted(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed())
                    .toList();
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
        public void draw(GuiGraphics graphics, Minecraft mc, int width, int height) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return;
            }
            int x = width - 22;
            int y = height / 2 - 36;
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
        public void draw(GuiGraphics graphics, Minecraft mc, int width, int height) {
            LocalPlayer p = mc.player;
            if (p == null) {
                return;
            }
            int left = width / 2 - 81;
            int top = 22;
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
}
