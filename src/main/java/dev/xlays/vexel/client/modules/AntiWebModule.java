package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Clears the slowdown that cobwebs, berry bushes and similar blocks apply. Needs the Entity.stuckSpeedMultiplier access transformer. */
public final class AntiWebModule extends ClientModule {
    public AntiWebModule() {
        super("AntiWeb", "Removes cobweb and bush slowdown.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null) {
            player.stuckSpeedMultiplier = Vec3.ZERO;
        }
    }
}
