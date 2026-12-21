package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Marks where a player was standing when they left the server. */
public final class LogoutSpotsModule extends ClientModule {
    private record Seen(String name, Vec3 pos) {
    }

    private static final int MAX_SPOTS = 20;

    private final Map<UUID, Seen> lastSeen = new HashMap<>();
    private final List<Seen> spots = new ArrayList<>();
    private Object lastLevel;

    public LogoutSpotsModule() {
        super("LogoutSpots", "Marks where players logged out.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.getConnection() == null) {
            return;
        }
        if (mc.level != lastLevel) {
            lastSeen.clear();
            spots.clear();
            lastLevel = mc.level;
        }
        Set<UUID> visible = new HashSet<>();
        for (AbstractClientPlayer other : mc.level.players()) {
            if (other == mc.player) {
                continue;
            }
            visible.add(other.getUUID());
            lastSeen.put(other.getUUID(), new Seen(other.getName().getString(), other.position()));
        }
        var iterator = lastSeen.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (visible.contains(entry.getKey())) {
                continue;
            }
            // Out of render distance but still listed means they did not leave.
            if (mc.getConnection().getPlayerInfo(entry.getKey()) == null) {
                spots.add(entry.getValue());
                while (spots.size() > MAX_SPOTS) {
                    spots.remove(0);
                }
                iterator.remove();
            }
        }
    }

    @Override
    public void onRender(RenderContext ctx) {
        for (Seen spot : spots) {
            Vec3 p = spot.pos();
            AABB box = new AABB(p.x - 0.3, p.y, p.z - 0.3, p.x + 0.3, p.y + 1.8, p.z + 0.3);
            ctx.box(box, 0xFFFF55FF);
            double[] top = ctx.project(new Vec3(p.x, p.y + 2.0, p.z));
            if (top != null) {
                ctx.textCentered(spot.name() + " (logged out)", top[0], top[1] - 9, 0xFFFF55FF);
            }
        }
    }

    @Override
    protected void onDisable() {
        lastSeen.clear();
        spots.clear();
    }
}
