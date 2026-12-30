package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/** Attacks the closest valid target in range once the weapon cooldown has recharged. */
public final class KillAuraModule extends ClientModule {
    private final NumberSetting range = add(new NumberSetting("Range", 3.5, 1.0, 6.0));
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting mobs = add(new BoolSetting("Mobs", true));

    public KillAuraModule() {
        super("KillAura", "Automatically attacks the nearest target in range.", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (Hooks.pauseCombat || Hooks.comboActive) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null
                || !player.isAlive() || player.getAttackStrengthScale(0.5f) < 1.0f) {
            return;
        }
        Entity target = null;
        double best = range.get() * range.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!isValid(player, entity)) {
                continue;
            }
            double distance = player.distanceToSqr(entity);
            if (distance <= best) {
                best = distance;
                target = entity;
            }
        }
        if (target != null) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    private boolean isValid(LocalPlayer self, Entity entity) {
        if (entity == self || !(entity instanceof LivingEntity living) || !living.isAlive()
                || entity instanceof ArmorStand) {
            return false;
        }
        return entity instanceof Player ? players.get() : mobs.get();
    }
}
