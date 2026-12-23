package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Real outline ESP: the game's own spectral outline, drawn through walls, in a color per kind. */
public final class GlowModule extends ClientModule implements Hooks.GlowSource {
    private final BoolSetting players = add(new BoolSetting("Players", true));
    private final BoolSetting hostiles = add(new BoolSetting("Hostile Mobs", true));
    private final BoolSetting animals = add(new BoolSetting("Animals", false));
    private final BoolSetting items = add(new BoolSetting("Items", false));

    public GlowModule() {
        super("Glow", "Outlines entities through walls.", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        Hooks.glow = this;
    }

    @Override
    protected void onDisable() {
        if (Hooks.glow == this) {
            Hooks.glow = null;
        }
    }

    @Override
    public Integer colorFor(Entity entity) {
        if (entity == Minecraft.getInstance().player) {
            return null;
        }
        if (entity instanceof Player) {
            return players.get() ? 0xFF5555 : null;
        }
        if (entity instanceof Enemy) {
            return hostiles.get() ? 0xFFAA00 : null;
        }
        if (entity instanceof Animal) {
            return animals.get() ? 0x55FF55 : null;
        }
        if (entity instanceof ItemEntity) {
            return items.get() ? 0x55FFFF : null;
        }
        return null;
    }
}
