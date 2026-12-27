package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;

/** Small modules whose whole effect is a switch read by a mixin. */
public final class FlagModules {
    private FlagModules() {
    }

    public static final class Velocity extends ClientModule {
        public Velocity() {
            super("Velocity", "Ignores knockback.", Category.COMBAT);
        }

        @Override
        protected void onEnable() {
            Hooks.noKnockback = true;
        }

        @Override
        protected void onDisable() {
            Hooks.noKnockback = false;
        }
    }

    public static final class NoSlow extends ClientModule {
        public NoSlow() {
            super("NoSlow", "No movement slowdown while using items.", Category.MOVEMENT);
        }

        @Override
        protected void onEnable() {
            Hooks.noSlow = true;
        }

        @Override
        protected void onDisable() {
            Hooks.noSlow = false;
        }
    }

    public static final class NoHurtCam extends ClientModule {
        public NoHurtCam() {
            super("NoHurtCam", "No camera shake when you take damage.", Category.RENDER);
        }

        @Override
        protected void onEnable() {
            Hooks.noHurtCam = true;
        }

        @Override
        protected void onDisable() {
            Hooks.noHurtCam = false;
        }
    }
}
