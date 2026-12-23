package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Reels in when the bobber splash sound plays, then casts again. Hold a fishing rod and cast once
 * to start it. Detection is by sound, so it needs the sound effects volume above zero.
 */
public final class AutoFishModule extends ClientModule {
    private static final String SPLASH = "entity.fishing_bobber.splash";

    private final NumberSetting recastDelay = add(new NumberSetting("Recast Delay Ticks", 15, 5, 60));
    private volatile boolean bite;
    private int recastIn = -1;

    public AutoFishModule() {
        super("AutoFish", "Reels in and recasts when a fish bites.", Category.MISC);
        NeoForge.EVENT_BUS.addListener(this::onSound);
    }

    private void onSound(PlaySoundEvent event) {
        if (isEnabled() && event.getName() != null && event.getName().endsWith(SPLASH)) {
            bite = true;
        }
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || !player.getMainHandItem().is(Items.FISHING_ROD)) {
            bite = false;
            recastIn = -1;
            return;
        }
        if (recastIn > 0) {
            recastIn--;
            return;
        }
        if (recastIn == 0) {
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            recastIn = -1;
            return;
        }
        if (bite && player.fishing != null) {
            bite = false;
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            recastIn = recastDelay.getInt();
        }
    }

    @Override
    protected void onDisable() {
        bite = false;
        recastIn = -1;
    }
}
