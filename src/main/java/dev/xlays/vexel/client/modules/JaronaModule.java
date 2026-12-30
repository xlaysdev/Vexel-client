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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Elytra + mace combo bot. While you glide it picks the nearest valid target, turns you toward it
 * (smoothly, with optional lead), keeps the mace in your hand so its cooldown stays charged, boosts
 * with a firework from your off hand when you slow down, and attacks once the target is in reach.
 * When gliding ends or no target is left it puts your hotbar slot back. You do not have to aim.
 */
public final class JaronaModule extends ClientModule {
    private static final int LOST_TARGET_TICKS = 30;
    private static final int GLIDE_GRACE_TICKS = 6;

    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", "Players", "Mobs", "Players + Mobs"));
    private final NumberSetting searchRange = add(new NumberSetting("Search Range", 48, 8, 96));
    private final NumberSetting reach = add(new NumberSetting("Attack Reach", 3.0, 2.0, 6.0));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed (deg/tick)", 25, 2, 90));
    private final BoolSetting lead = add(new BoolSetting("Lead Moving Targets", true));
    private final BoolSetting firework = add(new BoolSetting("Boost With Off-hand Firework", true));
    private final NumberSetting minSpeed = add(new NumberSetting("Boost Below Speed", 1.0, 0.3, 3.0));
    private final NumberSetting minCharge = add(new NumberSetting("Min Attack Charge", 0.9, 0.1, 1.0));

    private LivingEntity target;
    private int previousSlot = -1;
    private int lostTicks;
    private int groundTicks;
    private int boostCooldown;
    private boolean engaged;

    public JaronaModule() {
        super("Jarona", "Elytra + mace combo: flies at the nearest target, hits it with the mace. No aiming needed.",
                Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || !player.isAlive() || mc.screen != null) {
            disengage(mc);
            return;
        }
        if (boostCooldown > 0) {
            boostCooldown--;
        }
        if (!player.isFallFlying()) {
            if (engaged && ++groundTicks > GLIDE_GRACE_TICKS) {
                disengage(mc);
            }
            return;
        }
        groundTicks = 0;
        int maceSlot = findHotbar(player.getInventory(), "mace");
        if (maceSlot < 0) {
            disengage(mc);
            return;
        }
        if (target == null || !valid(player, target) || tickOffset(player) == 0 && closer(player, mc) != target) {
            target = pick(mc, player);
        }
        if (target == null) {
            if (engaged && ++lostTicks > LOST_TARGET_TICKS) {
                disengage(mc);
            }
            return;
        }
        lostTicks = 0;
        engage(player, maceSlot);

        aim(player);
        maybeBoost(mc, player);
        tryAttack(mc, player);
    }

    private static int tickOffset(LocalPlayer player) {
        return player.tickCount % 10;
    }

    private LivingEntity closer(LocalPlayer player, Minecraft mc) {
        LivingEntity best = pick(mc, player);
        return best == null ? target : best;
    }

    private void engage(LocalPlayer player, int maceSlot) {
        Inventory inventory = player.getInventory();
        if (!engaged) {
            engaged = true;
            Hooks.comboActive = true;
            previousSlot = inventory.getSelectedSlot();
        }
        if (inventory.getSelectedSlot() != maceSlot) {
            inventory.setSelectedSlot(maceSlot);
        }
    }

    private LivingEntity pick(Minecraft mc, LocalPlayer player) {
        LivingEntity best = null;
        double bestDistance = searchRange.get() * searchRange.get();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && valid(player, living)) {
                double d = player.distanceToSqr(living);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = living;
                }
            }
        }
        return best;
    }

    private boolean valid(LocalPlayer player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity instanceof ArmorStand || entity.isSpectator()
                || player.isAlliedTo(entity) || player.distanceToSqr(entity) > searchRange.get() * searchRange.get()) {
            return false;
        }
        boolean isPlayer = entity instanceof Player;
        return switch (targets.get()) {
            case "Players" -> isPlayer;
            case "Mobs" -> !isPlayer;
            default -> true;
        };
    }

    private void aim(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 point = target.getBoundingBox().getCenter();
        if (lead.get()) {
            double ticks = AimMath.leadTicks(eye.distanceTo(point), player.getDeltaMovement().length(), 10.0);
            point = point.add(target.getDeltaMovement().scale(ticks));
        }
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        float step = (float) turnSpeed.get();
        player.setYRot(AimMath.step(player.getYRot(), AimMath.yawTo(dx, dz), step));
        player.setXRot(Math.max(-90.0f, Math.min(90.0f,
                AimMath.step(player.getXRot(), AimMath.pitchTo(dx, dy, dz), step))));
    }

    private void maybeBoost(Minecraft mc, LocalPlayer player) {
        if (!firework.get() || boostCooldown > 0 || player.getDeltaMovement().length() >= minSpeed.get()) {
            return;
        }
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty() && BuiltInRegistries.ITEM.getKey(off.getItem()).getPath().equals("firework_rocket")) {
            mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
            boostCooldown = 20;
        }
    }

    private void tryAttack(Minecraft mc, LocalPlayer player) {
        AABB box = target.getBoundingBox();
        double distSq = box.distanceToSqr(player.getEyePosition());
        if (distSq <= reach.get() * reach.get() && player.getAttackStrengthScale(0.5f) >= minCharge.get()) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    private static int findHotbar(Inventory inventory, String path) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(path)) {
                return i;
            }
        }
        return -1;
    }

    private void disengage(Minecraft mc) {
        if (engaged && mc.player != null && previousSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(previousSlot);
        }
        engaged = false;
        previousSlot = -1;
        target = null;
        lostTicks = 0;
        groundTicks = 0;
        Hooks.comboActive = false;
    }

    @Override
    protected void onDisable() {
        disengage(Minecraft.getInstance());
    }
}
