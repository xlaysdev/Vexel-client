package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.AimMath;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.ModeSetting;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Attacks the closest valid target in range once the weapon cooldown has recharged. With Rotate set
 * to Silent, the server sees you turning to the target's head while your own view stays where it is.
 * The attack is only sent after a packet with that rotation has gone out.
 */
public final class KillAuraModule extends ClientModule {
    private final NumberSetting range = add(new NumberSetting("Range", 3.5, 1.0, 6.0));
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting mobs = add(new BoolSetting("Mobs", true));
    private final ModeSetting rotate = add(new ModeSetting("Rotate", "Silent", "None", "Silent"));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed (deg/tick)", 60, 5, 180));
    private final BoolSetting needSight = add(new BoolSetting("Require Line Of Sight", true));

    private float yaw;
    private float pitch;
    private boolean rotationSent;

    public KillAuraModule() {
        super("KillAura", "Automatically attacks the nearest target in range.", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (Hooks.pauseCombat || Hooks.comboActive || player == null || mc.level == null || mc.gameMode == null
                || mc.screen != null || !player.isAlive()) {
            stopSilent();
            return;
        }
        LivingEntity target = null;
        double best = range.get() * range.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!isValid(player, entity)) {
                continue;
            }
            double distance = player.distanceToSqr(entity);
            if (distance <= best && (!needSight.get() || player.hasLineOfSight(entity))) {
                best = distance;
                target = (LivingEntity) entity;
            }
        }
        if (target == null) {
            stopSilent();
            return;
        }
        boolean aimed = true;
        if (rotate.is("Silent")) {
            if (!Hooks.silentActive) {
                yaw = player.getYRot();
                pitch = player.getXRot();
                rotationSent = false;
            }
            Vec3 eye = player.getEyePosition();
            Vec3 head = target.getEyePosition();
            double dx = head.x - eye.x;
            double dy = head.y - eye.y;
            double dz = head.z - eye.z;
            float wantYaw = AimMath.yawTo(dx, dz);
            float wantPitch = AimMath.pitchTo(dx, dy, dz);
            float step = (float) turnSpeed.get();
            yaw = AimMath.step(yaw, wantYaw, step);
            pitch = Math.max(-90.0f, Math.min(90.0f, AimMath.step(pitch, wantPitch, step)));
            Hooks.silentYaw = yaw;
            Hooks.silentPitch = pitch;
            boolean wasSent = rotationSent;
            Hooks.silentActive = true;
            rotationSent = true;
            aimed = wasSent && Math.abs(AimMath.delta(yaw, wantYaw)) < 2.0f
                    && Math.abs(AimMath.delta(pitch, wantPitch)) < 2.0f;
        }
        if (aimed && player.getAttackStrengthScale(0.5f) >= 1.0f) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    private void stopSilent() {
        if (Hooks.silentActive) {
            Hooks.silentActive = false;
        }
        rotationSent = false;
    }

    private boolean isValid(LocalPlayer self, Entity entity) {
        if (entity == self || !(entity instanceof LivingEntity living) || !living.isAlive()
                || entity instanceof ArmorStand) {
            return false;
        }
        return entity instanceof Player ? players.get() : mobs.get();
    }

    @Override
    protected void onDisable() {
        stopSilent();
    }
}
