package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/** Attacks only when the crosshair is on a living entity and the cooldown has recharged. */
public final class TriggerbotModule extends ClientModule {
    public TriggerbotModule() {
        super("Triggerbot", "Attacks whatever your crosshair is on.", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (Hooks.pauseCombat || Hooks.comboActive) {
            return;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.screen != null || !player.isAlive()
                || player.getAttackStrengthScale(0.5f) < 1.0f) {
            return;
        }
        if (mc.hitResult instanceof EntityHitResult hit) {
            Entity entity = hit.getEntity();
            if (entity instanceof LivingEntity living && living.isAlive()) {
                mc.gameMode.attack(player, entity);
                player.swing(InteractionHand.MAIN_HAND);
            }
        }
    }
}
