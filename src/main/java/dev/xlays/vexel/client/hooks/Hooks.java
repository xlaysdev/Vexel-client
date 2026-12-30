package dev.xlays.vexel.client.hooks;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Static switchboard between the mixins and the modules. Mixin classes may only be touched by the
 * mixin system, so they call these plain static methods instead of referencing modules directly.
 * Fields are volatile because chunk meshing runs on worker threads.
 */
public final class Hooks {
    /** Where the camera should be this frame. {@code position} may be null to keep the vanilla position. */
    public record CameraState(Vec3 position, float yaw, float pitch, boolean detached) {
    }

    public interface CameraSource {
        CameraState state(float partialTick);

        /** Mouse movement that would normally turn the player, in raw mouse units. */
        void turn(double yawDelta, double pitchDelta);

        /** True to stop movement keys from moving the player. */
        boolean blocksPlayerInput();
    }

    /** Returns an RGB outline color for entities that should glow, or null for the rest. */
    public interface GlowSource {
        Integer colorFor(Entity entity);
    }

    public interface BlockFilter {
        boolean visible(BlockState state);
    }

    /** True while AutoEat is eating: attack modules (Triggerbot, KillAura) hold fire until it ends. */
    public static volatile boolean pauseCombat;
    /** True while a combo bot (Jarona) is flying and fighting: other attack modules and AutoEat stay out of the way. */
    public static volatile boolean comboActive;
    /**
     * Server-side rotation. While {@code silentActive} is set, the rotation packets sent to the server
     * carry these angles while your own view and movement keep the real ones.
     */
    public static volatile boolean silentActive;
    public static volatile float silentYaw;
    public static volatile float silentPitch;
    public static volatile CameraSource camera;
    public static volatile GlowSource glow;
    public static volatile BlockFilter xray;
    public static volatile boolean noKnockback;
    public static volatile boolean noSlow;
    public static volatile boolean noHurtCam;

    private Hooks() {
    }

    public static boolean onTurn(Entity entity, double yawDelta, double pitchDelta) {
        CameraSource source = camera;
        if (source == null || entity != Minecraft.getInstance().player) {
            return false;
        }
        source.turn(yawDelta, pitchDelta);
        return true;
    }

    public static boolean blocksPlayerInput() {
        CameraSource source = camera;
        return source != null && source.blocksPlayerInput();
    }

    public static boolean shouldGlow(Entity entity) {
        GlowSource source = glow;
        return source != null && source.colorFor(entity) != null;
    }

    public static Integer glowColor(Entity entity) {
        GlowSource source = glow;
        return source == null ? null : source.colorFor(entity);
    }

    public static boolean cancelMotion(int entityId) {
        if (!noKnockback) {
            return false;
        }
        var player = Minecraft.getInstance().player;
        return player != null && player.getId() == entityId;
    }

    /** Null when X-Ray is off, otherwise whether faces of this block should be drawn. */
    public static Boolean xrayVisible(BlockState state) {
        BlockFilter filter = xray;
        return filter == null ? null : filter.visible(state);
    }
}
