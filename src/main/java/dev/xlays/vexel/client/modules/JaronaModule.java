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
 * Fully automatic elytra + mace combo. With the module on and a target in range it equips the
 * elytra, brings the mace into your hand and a firework into your off hand, jumps, opens the
 * elytra, flies at the target (turning your character, lead included), boosts when slow and hits
 * with the mace. Afterwards it puts every item back where it was. Your own view stays free: the
 * camera is detached from the character while this runs, so you can look anywhere.
 */
public final class JaronaModule extends ClientModule implements Hooks.CameraSource {
    private enum Phase { IDLE, PREPARE, LAUNCH, FLY, RESTORE }

    private static final int CHEST_MENU_SLOT = InventoryLayout.ARMOR_FIRST_MENU_SLOT + 1;

    private final ModeSetting targets = add(new ModeSetting("Targets", "Players", "Players", "Mobs", "Players + Mobs"));
    private final NumberSetting searchRange = add(new NumberSetting("Search Range", 48, 8, 96));
    private final NumberSetting minLaunchDistance = add(new NumberSetting("Launch From Distance", 10, 4, 60));
    private final NumberSetting reach = add(new NumberSetting("Attack Reach", 3.0, 2.0, 6.0));
    private final NumberSetting turnSpeed = add(new NumberSetting("Turn Speed (deg/tick)", 25, 2, 90));
    private final BoolSetting lead = add(new BoolSetting("Lead Moving Targets", true));
    private final BoolSetting firework = add(new BoolSetting("Boost With Firework", true));
    private final NumberSetting minSpeed = add(new NumberSetting("Boost Below Speed", 1.0, 0.3, 3.0));
    private final NumberSetting minCharge = add(new NumberSetting("Min Attack Charge", 0.9, 0.1, 1.0));
    private final BoolSetting silentAim = add(new BoolSetting("Silent Aim At Head", true));
    private final BoolSetting keepView = add(new BoolSetting("Keep My View Free", true));
    private final NumberSetting restartDelay = add(new NumberSetting("Restart Delay Seconds", 3, 0, 30));

    private Phase phase = Phase.IDLE;
    private LivingEntity target;
    private final Deque<int[]> undo = new ArrayDeque<>();
    private int previousSlot = -1;
    private int actionCooldown;
    private int restartCooldown;
    private int lostTicks;
    private int groundTicks;
    private int boostCooldown;
    private int launchTicks;
    private int prepareFailures;
    private boolean jumpHeld;
    private float viewYaw;
    private float viewPitch;
    private boolean viewOwned;
    private float wantYaw;
    private float wantPitch;
    private boolean silentSent;

    public JaronaModule() {
        super("Jarona", "Automatic elytra + mace combo: equips, launches, flies to the nearest target and hits it.",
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
        if (actionCooldown > 0) {
            actionCooldown--;
        }
        if (restartCooldown > 0) {
            restartCooldown--;
        }
        if (boostCooldown > 0) {
            boostCooldown--;
        }
        switch (phase) {
            case IDLE -> idle(mc, player);
            case PREPARE -> prepare(mc, player);
            case LAUNCH -> launch(mc, player);
            case FLY -> fly(mc, player);
            case RESTORE -> restore(mc, player);
        }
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
        phase = Phase.PREPARE;
        prepareFailures = 0;
        Hooks.comboActive = true;
        previousSlot = player.getInventory().getSelectedSlot();
    }

    private void prepare(Minecraft mc, LocalPlayer player) {
        if (mc.screen != null || target == null || !valid(player, target)) {
            phase = Phase.RESTORE;
            return;
        }
        if (actionCooldown > 0) {
            return;
        }
        int[] swap = nextPreparation(player);
        if (swap == null) {
            phase = Phase.LAUNCH;
            launchTicks = 0;
            return;
        }
        if (swap[0] < 0) {
            phase = Phase.RESTORE;
            restartCooldown = 20 * 10;
            return;
        }
        if (++prepareFailures > 8) {
            phase = Phase.RESTORE;
            restartCooldown = 20 * 10;
            return;
        }
        InventoryActions.swap(mc, player, swap[0], swap[1]);
        undo.push(swap);
        actionCooldown = 3;
    }

    /** Next inventory swap needed, null when everything is in place, {-1} when something required is missing. */
    private int[] nextPreparation(LocalPlayer player) {
        Inventory inv = player.getInventory();
        if (!path(player.getItemBySlot(EquipmentSlot.CHEST)).equals("elytra")) {
            int idx = find(inv, "elytra", 0, 36);
            return idx < 0 ? new int[] {-1, -1} : new int[] {InventoryLayout.menuSlot(idx), CHEST_MENU_SLOT};
        }
        int mace = find(inv, "mace", 0, 9);
        if (mace < 0) {
            int idx = find(inv, "mace", 9, 36);
            if (idx < 0) {
                return new int[] {-1, -1};
            }
            return new int[] {InventoryLayout.menuSlot(idx), InventoryLayout.menuSlot(inv.getSelectedSlot())};
        }
        if (firework.get() && !path(player.getOffhandItem()).equals("firework_rocket")) {
            int idx = find(inv, "firework_rocket", 0, 36);
            if (idx >= 0) {
                return new int[] {InventoryLayout.menuSlot(idx), InventoryLayout.OFFHAND_MENU_SLOT};
            }
        }
        return null;
    }

    private void launch(Minecraft mc, LocalPlayer player) {
        if (target == null || !valid(player, target) || ++launchTicks > 60) {
            phase = Phase.RESTORE;
            return;
        }
        int mace = find(player.getInventory(), "mace", 0, 9);
        if (mace < 0) {
            phase = Phase.RESTORE;
            return;
        }
        selectSlot(player, mace);
        takeView(player);
        aim(player);
        if (player.isFallFlying()) {
            phase = Phase.FLY;
            groundTicks = 0;
            lostTicks = 0;
            return;
        }
        if (player.onGround()) {
            mc.options.keyJump.setDown(true);
            jumpHeld = true;
        } else if (player.getDeltaMovement().y < 0.0) {
            player.tryToStartFallFlying();
        }
    }

    private void fly(Minecraft mc, LocalPlayer player) {
        if (!player.isFallFlying()) {
            if (++groundTicks > 6) {
                phase = Phase.RESTORE;
            }
            return;
        }
        groundTicks = 0;
        if (target == null || !valid(player, target) || player.tickCount % 10 == 0) {
            LivingEntity best = pick(mc, player);
            if (best != null) {
                target = best;
            }
        }
        if (target == null || !valid(player, target)) {
            if (++lostTicks > 30) {
                phase = Phase.RESTORE;
            }
            return;
        }
        lostTicks = 0;
        int mace = find(player.getInventory(), "mace", 0, 9);
        if (mace >= 0) {
            selectSlot(player, mace);
        }
        aim(player);
        boolean aimSent = true;
        if (silentAim.get()) {
            // The server is told the exact head angles; your steering (real rotation) stays smooth.
            aimSent = silentSent;
            Hooks.silentYaw = wantYaw;
            Hooks.silentPitch = wantPitch;
            Hooks.silentActive = true;
            silentSent = true;
        }
        boost(mc, player);
        double distSq = target.getBoundingBox().distanceToSqr(player.getEyePosition());
        if (aimSent && distSq <= reach.get() * reach.get() && player.getAttackStrengthScale(0.5f) >= minCharge.get()) {
            mc.gameMode.attack(player, target);
            player.swing(InteractionHand.MAIN_HAND);
        }
    }

    /** Puts items back after landing: never swaps the elytra off while still in the air. */
    private void restore(Minecraft mc, LocalPlayer player) {
        stopSilent();
        if (!player.onGround() && !player.isInWater() && player.isFallFlying()) {
            return;
        }
        if (!player.onGround() && !player.isInWater() && ++groundTicks < 200) {
            return;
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

    private void stopSilent() {
        if (silentSent || Hooks.silentActive) {
            Hooks.silentActive = false;
        }
        silentSent = false;
    }

    private void finish() {
        stopSilent();
        phase = Phase.IDLE;
        target = null;
        previousSlot = -1;
        groundTicks = 0;
        lostTicks = 0;
        launchTicks = 0;
        Hooks.comboActive = false;
        restartCooldown = (int) Math.round(restartDelay.get() * 20.0);
    }

    // ---------------------------------------------------------------- helpers

    private void aim(LocalPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 point = target.getEyePosition();
        if (lead.get()) {
            double ticks = AimMath.leadTicks(eye.distanceTo(point), player.getDeltaMovement().length(), 10.0);
            point = point.add(target.getDeltaMovement().scale(ticks));
        }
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
        if (!firework.get() || boostCooldown > 0 || player.getDeltaMovement().length() >= minSpeed.get()) {
            return;
        }
        if (path(player.getOffhandItem()).equals("firework_rocket")) {
            mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
            boostCooldown = 20;
        }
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

    private static void selectSlot(LocalPlayer player, int slot) {
        if (player.getInventory().getSelectedSlot() != slot) {
            player.getInventory().setSelectedSlot(slot);
        }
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

    /** Safe stop for level changes and death: no item swaps are possible, so just drop the state. */
    private void abort(Minecraft mc) {
        stopSilent();
        releaseView();
        if (jumpHeld) {
            mc.options.keyJump.setDown(false);
            jumpHeld = false;
        }
        undo.clear();
        phase = Phase.IDLE;
        target = null;
        previousSlot = -1;
        Hooks.comboActive = false;
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        releaseView();
        if (player != null && mc.gameMode != null && phase != Phase.IDLE && player.onGround()) {
            // on the ground: undo item moves right away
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
