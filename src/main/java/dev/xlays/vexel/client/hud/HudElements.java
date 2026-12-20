package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.Compass;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** The built-in HUD elements. Each one is a small class that only produces text lines. */
public final class HudElements {
    private HudElements() {
    }

    public static List<HudElement> createAll(ModuleManager manager) {
        Notifications notifications = new Notifications();
        manager.addToggleListener(notifications::push);
        return List.of(
                new Watermark(),
                new ActiveModules(manager),
                new Coordinates(),
                new Direction(),
                new BiomeName(),
                new ServerInfo(),
                new Ping(),
                new TargetInfo(),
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
}
