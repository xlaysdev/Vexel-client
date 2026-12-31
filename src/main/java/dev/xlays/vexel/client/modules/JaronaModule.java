package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.InventoryActions;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.AimMath;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.InventoryLayout;
import dev.xlays.vexel.module.ModeSetting;
import dev.xlays.vexel.module.NumberSetting;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Automatic elytra + mace combo, in the order the technique works: equip the elytra, take off, climb
 * with fireworks, glide over the target, take the elytra OFF in the air (gliding keeps resetting
 * your fall distance, so you must stop gliding to build it), fall with the mace in hand and smash
 * the target. If the target disappears mid-fall it puts the elytra back on and glides again.
 * Afterwards every moved item goes back. Your own view stays free; the server gets a head-aimed
 * silent rotation for the hit.
 */
public final class JaronaModule extends ClientModule implements Hooks.CameraSource {
    private enum Phase { IDLE, PREPARE, LAUNCH, CLIMB, POSITION, FALL, RESTORE }

    private static final int CHEST_MENU_SLOT = InventoryLayout.ARMOR_FIRST_MENU_SLOT + 1;

    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", "Players", "Mobs", "Players + Mobs"));
    private final NumberSetting searchRange = add(new NumberSetting("Search Range", 48, 8, 96));
    private final NumberSetting minLaunchDistance = add(new NumberSetting("Launch From Distance", 10, 4, 60));
    private final NumberSetting dropHeight = add(new NumberSetting("Drop Height (blocks above target)", 18, 6, 60));
    private final NumberSetting releaseDistance = add(new NumberSetting("Release Distance (horizontal)", 8, 3, 25));
    private final NumberSetting reach = add(new NumberSetting("Attack Reach", 3.0, 2.0, 6.0));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed (deg/tick)", 25, 2, 90));
    private final BoolSetting lead = add(new BoolSetting("Lead Moving Targets", true));
    private final NumberSetting minSpeed = add(new NumberSetting("Boost Below Speed", 1.0, 0.3, 3.0));
    private final NumberSetting minCharge = add(new NumberSetting("Min Attack Charge", 0.9, 0.1, 1.0));
    private final BoolSetting silentAim = add(new BoolSetting("Silent Aim At Head", true));
    private final BoolSetting keepView = add(new BoolSetting("Keep My View Free", true));
    private final NumberSetting restartDelay = add(new NumberSetting("Restart Delay Seconds", 3, 0, 30));

    private Phase phase = Phase.IDLE;
    private LivingEntity target;
    private final Deque<int[]> undo = new ArrayDeque<>();
    private int[] elytraSwap;
    private int previousSlot = -1;
    private int actionCooldown;
    private int restartCooldown;
    private int lostTicks;
    private int groundTicks;
    private int boostCooldown;
    private int phaseTicks;
    private int prepareFailures;
    private boolean jumpHeld;
    private boolean forwardHeld;
    private float viewYaw;
    private float viewPitch;
    private boolean viewOwned;
    private float wantYaw;
    private float wantPitch;
    private boolean silentSent;

    public JaronaModule() {
        super("Jarona", "Elytra + mace combo: climb, take the elytra off over the target, fall and smash with the mace.",
                Category.ABILITIES);
    }

    // ---------------------------------------------------------------- tick

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || !player.isAlive()) {
            abort(mc);
            return;
        }
        if (jumpHeld) {
            mc.options.keyJump.setDown(false);
            jumpHeld = false;
        }
        if (phase != Phase.FALL && forwardHeld) {
            mc.options.keyUp.setDown(false);
            forwardHeld = false;
        }
        if (actionCooldown > 0) {
            actionCooldown--;
        }
        if (restartCooldown > 0) {
            restartCooldown--;
        }
        if (boostCooldown > 0) {
            boostCooldown--;
        }
        phaseTicks++;
        switch (phase) {
            case IDLE -> idle(mc, player);
            case PREPARE -> prepare(mc, player);
            case LAUNCH -> launch(mc, player);
            case CLIMB -> climb(mc, player);
            case POSITION -> position(mc, player);
            case FALL -> fall(mc, player);
            case RESTORE -> restore(mc, player);
        }
    }

    private void enter(Phase next) {
        phase = next;
        phaseTicks = 0;
    }

    private void idle(Minecraft mc, LocalPlayer player) {
        if (restartCooldown > 0 || mc.screen != null || player.isPassenger() || player.isInWater()
                || player.isFallFlying() || !player.onGround()) {
            return;
        }
        LivingEntity candidate = pick(mc, player);
        if (candidate == null || player.distanceTo(candidate) < minLaunchDistance.get()) {
            return;
        }
        target = candidate;
        prepareFailures = 0;
        elytraSwap = null;
        Hooks.comboActive = true;
        previousSlot = player.getInventory().getSelectedSlot();
        enter(Phase.PREPARE);
    }

    private void prepare(Minecraft mc, LocalPlayer player) {
        if (mc.screen != null || target == null || !valid(player, target)) {
            enter(Phase.RESTORE);
            return;
        }
        if (actionCooldown > 0) {
            return;
        }
        int[] swap = nextPreparation(player);
        if (swap == null) {
            enter(Phase.LAUNCH);
            return;
        }
        if (swap[0] < 0 || ++prepareFailures > 8) {
            restartCooldown = 20 * 10;
            enter(Phase.RESTORE);
            return;
        }
        InventoryActions.swap(mc, player, swap[0], swap[1]);
        undo.push(swap);
        if (swap[1] == CHEST_MENU_SLOT) {
            elytraSwap = swap;
        }
        actionCooldown = 3;
    }

    /** Next swap needed, null when ready, {-1,-1} when something required is missing (elytra, mace, firework). */
    private int[] nextPreparation(LocalPlayer player) {
        Inventory inv = player.getInventory();
        if (!path(player.getItemBySlot(EquipmentSlot.CHEST)).equals("elytra")) {
            int idx = find(inv, "elytra", 0, 36);
            return idx < 0 ? new int[] {-1, -1} : new int[] {InventoryLayout.menuSlot(idx), CHEST_MENU_SLOT};
        }
        if (find(inv, "mace", 0, 9) < 0) {
            int idx = find(inv, "mace", 9, 36);
            if (idx < 0) {
                return new int[] {-1, -1};
            }
            return new int[] {InventoryLayout.menuSlot(idx), InventoryLayout.menuSlot(inv.getSelectedSlot())};
        }
        if (!path(player.getOffhandItem()).equals("firework_rocket")) {
            int idx = find(inv, "firework_rocket", 0, 36);
            return idx < 0 ? new int[] {-1, -1}
                    : new int[] {InventoryLayout.menuSlot(idx), InventoryLayout.OFFHAND_MENU_SLOT};
        }
        return null;
    }

    private void launch(Minecraft mc, LocalPlayer player) {
        if (target == null || !valid(player, target) || phaseTicks > 60) {
            enter(Phase.RESTORE);
            return;
        }
        holdMace(player);
        takeView(player);
        if (player.isFallFlying()) {
            enter(Phase.CLIMB);
            return;
        }
        faceHorizontally(player);
        if (player.onGround()) {
            mc.options.keyJump.setDown(true);
            jumpHeld = true;
        } else if (player.getDeltaMovement().y < 0.0) {
            player.tryToStartFallFlying();
        }
    }

    /** Fly toward the target while climbing with fireworks until high enough above it. */
    private void climb(Minecraft mc, LocalPlayer player) {
        if (!stillGliding(player) || !targetOk(mc, player)) {
            return;
        }
        holdMace(player);
        Vec3 t = target.position();
        turnToward(player, new Vec3(t.x, player.getY() + 30.0, t.z));
        boost(mc, player);
        if (player.getY() >= target.getY() + dropHeight.get()) {
            enter(Phase.POSITION);
        } else if (phaseTicks > 20 * 25) {
            enter(Phase.RESTORE);
        }
    }

    /** Level glide until we are close enough horizontally to drop onto the target. */
    private void position(Minecraft mc, LocalPlayer player) {
        if (!stillGliding(player) || !targetOk(mc, player)) {
            return;
        }
        holdMace(player);
        Vec3 t = target.position();
        double dx = t.x - player.getX();
        double dz = t.z - player.getZ();
        turnToward(player, new Vec3(t.x, player.getY(), t.z));
        boost(mc, player);
        if (Math.hypot(dx, dz) <= releaseDistance.get()) {
            releaseElytra(mc, player);
        } else if (player.getY() < target.getY() + dropHeight.get() * 0.5 || phaseTicks > 20 * 20) {
            enter(Phase.CLIMB);
        }
    }

    /** Takes the elytra off in the air so the fall distance can build up. */
    private void releaseElytra(Minecraft mc, LocalPlayer player) {
        if (elytraSwap != null) {
            InventoryActions.swap(mc, player, elytraSwap[0], elytraSwap[1]);
            undo.remove(elytraSwap);
        }
        enter(Phase.FALL);
    }

    private void fall(Minecraft mc, LocalPlayer player) {
        if (player.onGround() || player.isInWater()) {
            stopSilent();
            enter(Phase.RESTORE);
            return;
        }
        if (target == null || !valid(player, target)) {
            if (++lostTicks > 4) {
                recover(mc, player);
            }
            return;
        }
        lostTicks = 0;
        holdMace(player);
        Vec3 eye = player.getEyePosition();
        Vec3 point = target.getEyePosition();
        if (lead.get()) {
            double ticks = AimMath.leadTicks(eye.distanceTo(point), Math.max(1.0, player.getDeltaMovement().length()), 10.0);
            point = point.add(target.getDeltaMovement().scale(ticks));
        }
        double horizontal = Math.hypot(point.x - eye.x, point.z - eye.z);
        mc.options.keyUp.setDown(horizontal > 1.2);
        forwardHeld = horizontal > 1.2;
        turnToward(player, point);

        boolean aimSent = true;
        if (silentAim.get()) {
            aimSent = silentSent;
            Hooks.silentYaw = wantYaw;
            Hooks.silentPitch = wantPitch;
            Hooks.silentActive = true;
            silentSent = true;
        }
        double distSq = target.getBoundingBox().distanceToSqr(eye);
        if (aimSent && distSq <= reach.get() * reach.get() && player.getAttackStrengthScale(0.5f) >= minCharge.get()
                && player.hasLineOfSight(target)) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    /** Target vanished mid-fall: put the elytra back on and glide again so the fall does not hurt. */
    private void recover(Minecraft mc, LocalPlayer player) {
        stopSilent();
        if (elytraSwap != null && !path(player.getItemBySlot(EquipmentSlot.CHEST)).equals("elytra")) {
            InventoryActions.swap(mc, player, elytraSwap[0], elytraSwap[1]);
            undo.push(elytraSwap);
        }
        lostTicks = 0;
        enter(Phase.LAUNCH);
    }

    private boolean stillGliding(LocalPlayer player) {
        if (!player.isFallFlying()) {
            if (++groundTicks > 6) {
                groundTicks = 0;
                enter(Phase.RESTORE);
            }
            return false;
        }
        groundTicks = 0;
        return true;
    }

    private boolean targetOk(Minecraft mc, LocalPlayer player) {
        if (target == null || !valid(player, target) || player.tickCount % 10 == 0) {
            LivingEntity best = pick(mc, player);
            if (best != null) {
                target = best;
            }
        }
        if (target == null || !valid(player, target)) {
            if (++lostTicks > 30) {
                lostTicks = 0;
                enter(Phase.RESTORE);
            }
            return false;
        }
        lostTicks = 0;
        return true;
    }

    /** Puts items back after landing: never swaps the elytra off while still in the air. */
    private void restore(Minecraft mc, LocalPlayer player) {
        stopSilent();
        if (!player.onGround() && !player.isInWater()) {
            if (player.isFallFlying() || ++groundTicks < 200) {
                return;
            }
        }
        releaseView();
        if (actionCooldown > 0) {
            return;
        }
        int[] swap = undo.poll();
        if (swap != null) {
            InventoryActions.swap(mc, player, swap[0], swap[1]);
            actionCooldown = 3;
            return;
        }
        if (previousSlot >= 0) {
            player.getInventory().setSelectedSlot(previousSlot);
        }
        finish();
    }

    private void finish() {
        stopSilent();
        phase = Phase.IDLE;
        target = null;
        elytraSwap = null;
        previousSlot = -1;
        groundTicks = 0;
        lostTicks = 0;
        Hooks.comboActive = false;
        restartCooldown = (int) Math.round(restartDelay.get() * 20.0);
    }

    // ---------------------------------------------------------------- helpers

    private void holdMace(LocalPlayer player) {
        int mace = find(player.getInventory(), "mace", 0, 9);
        if (mace >= 0 && player.getInventory().getSelectedSlot() != mace) {
            player.getInventory().setSelectedSlot(mace);
        }
    }

    private void faceHorizontally(LocalPlayer player) {
        Vec3 t = target.position();
        turnToward(player, new Vec3(t.x, player.getEyeY(), t.z));
    }

    /** Turns the character toward a point (real rotation) and remembers the exact angles for the silent aim. */
    private void turnToward(LocalPlayer player, Vec3 point) {
        Vec3 eye = player.getEyePosition();
        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        wantYaw = AimMath.yawTo(dx, dz);
        wantPitch = Math.max(-90.0f, Math.min(90.0f, AimMath.pitchTo(dx, dy, dz)));
        float step = (float) turnSpeed.get();
        player.setYRot(AimMath.step(player.getYRot(), wantYaw, step));
        player.setXRot(Math.max(-90.0f, Math.min(90.0f, AimMath.step(player.getXRot(), wantPitch, step))));
    }

    private void boost(Minecraft mc, LocalPlayer player) {
        if (boostCooldown > 0 || player.getDeltaMovement().length() >= minSpeed.get()) {
            return;
        }
        if (path(player.getOffhandItem()).equals("firework_rocket")) {
            mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
            boostCooldown = 20;
        }
    }

    private void stopSilent() {
        if (silentSent || Hooks.silentActive) {
            Hooks.silentActive = false;
        }
        silentSent = false;
    }

    private LivingEntity pick(Minecraft mc, LocalPlayer player) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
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
                || player.isAlliedTo(entity)
                || player.distanceToSqr(entity) > searchRange.get() * searchRange.get()) {
            return false;
        }
        boolean isPlayer = entity instanceof Player;
        return switch (targets.get()) {
            case "Players" -> isPlayer;
            case "Mobs" -> !isPlayer;
            default -> true;
        };
    }

    private static String path(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    private static int find(Inventory inv, String path, int from, int to) {
        for (int i = from; i < to; i++) {
            if (path(inv.getItem(i)).equals(path)) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- free camera (view stays yours)

    private void takeView(LocalPlayer player) {
        if (viewOwned || !keepView.get() || Hooks.camera != null) {
            return;
        }
        viewYaw = player.getYRot();
        viewPitch = player.getXRot();
        Hooks.camera = this;
        viewOwned = true;
    }

    private void releaseView() {
        if (viewOwned && Hooks.camera == this) {
            Hooks.camera = null;
        }
        viewOwned = false;
    }

    @Override
    public Hooks.CameraState state(float partialTick) {
        return new Hooks.CameraState(null, viewYaw, viewPitch, false);
    }

    @Override
    public void turn(double yawDelta, double pitchDelta) {
        viewYaw += (float) (yawDelta * 0.15);
        viewPitch = Math.max(-90.0f, Math.min(90.0f, viewPitch + (float) (pitchDelta * 0.15)));
    }

    @Override
    public boolean blocksPlayerInput() {
        return false;
    }

    // ---------------------------------------------------------------- lifecycle

    private void abort(Minecraft mc) {
        stopSilent();
        releaseView();
        if (jumpHeld) {
            mc.options.keyJump.setDown(false);
            jumpHeld = false;
        }
        if (forwardHeld) {
            mc.options.keyUp.setDown(false);
            forwardHeld = false;
        }
        undo.clear();
        elytraSwap = null;
        phase = Phase.IDLE;
        target = null;
        previousSlot = -1;
        Hooks.comboActive = false;
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.gameMode != null && phase != Phase.IDLE && player.onGround()) {
            int[] swap;
            while ((swap = undo.poll()) != null) {
                InventoryActions.swap(mc, player, swap[0], swap[1]);
            }
            if (previousSlot >= 0) {
                player.getInventory().setSelectedSlot(previousSlot);
            }
        }
        abort(mc);
    }
}
