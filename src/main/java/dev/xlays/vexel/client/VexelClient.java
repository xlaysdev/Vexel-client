package dev.xlays.vexel.client;

import dev.xlays.vexel.Vexel;
import dev.xlays.vexel.client.hud.HudElement;
import dev.xlays.vexel.client.hud.HudElements;
import dev.xlays.vexel.client.hud.HudRenderer;
import dev.xlays.vexel.client.modules.AutoMineModule;
import dev.xlays.vexel.client.modules.AutoRespawnModule;
import dev.xlays.vexel.client.modules.AutoToolModule;
import dev.xlays.vexel.client.modules.AutoTotemModule;
import dev.xlays.vexel.client.modules.AutoWalkModule;
import dev.xlays.vexel.client.modules.FastClimbModule;
import dev.xlays.vexel.client.modules.FlyModule;
import dev.xlays.vexel.client.modules.FullbrightModule;
import dev.xlays.vexel.client.modules.KillAuraModule;
import dev.xlays.vexel.client.modules.ParkourModule;
import dev.xlays.vexel.client.modules.ReverseStepModule;
import dev.xlays.vexel.client.modules.SpeedModule;
import dev.xlays.vexel.client.modules.SprintModule;
import dev.xlays.vexel.client.modules.StepModule;
import dev.xlays.vexel.client.modules.TriggerbotModule;
import dev.xlays.vexel.client.modules.ZoomModule;
import dev.xlays.vexel.module.ConfigStore;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * Owns the module list and the HUD elements and connects them to the game's events.
 * The only key the client reads is the one that opens the menu; modules have no keybinds.
 */
public final class VexelClient {
    private static final int MENU_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

    private final ModuleManager manager = new ModuleManager();
    private final List<HudElement> hud;
    private final Path configFile = FMLPaths.CONFIGDIR.get().resolve("vexel.properties");
    private final ZoomModule zoom = new ZoomModule();

    public VexelClient() {
        manager.register(new KillAuraModule());
        manager.register(new TriggerbotModule());

        manager.register(new FlyModule());
        manager.register(new SpeedModule());
        manager.register(new SprintModule());
        manager.register(new StepModule());
        manager.register(new FastClimbModule());
        manager.register(new ParkourModule());
        manager.register(new ReverseStepModule());
        manager.register(new AutoWalkModule());

        manager.register(new FullbrightModule());
        manager.register(zoom);

        manager.register(new AutoRespawnModule());
        manager.register(new AutoTotemModule());
        manager.register(new AutoToolModule());

        manager.register(new AutoMineModule());

        hud = HudElements.createAll(manager);

        try {
            ConfigStore.load(configFile, manager.modules(), hud);
        } catch (IOException e) {
            Vexel.LOGGER.warn("Could not read {}: {}", configFile, e.toString());
        }

        NeoForge.EVENT_BUS.addListener(this::onKey);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onRenderGui);
        NeoForge.EVENT_BUS.addListener(this::onComputeFov);
    }

    private void save() {
        try {
            ConfigStore.save(configFile, manager.modules(), hud);
        } catch (IOException e) {
            Vexel.LOGGER.warn("Could not write {}: {}", configFile, e.toString());
        }
    }

    private void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() == GLFW.GLFW_PRESS && event.getKey() == MENU_KEY && mc.screen == null) {
            mc.setScreen(new ModulesScreen(manager, hud, this::save));
        }
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        for (Module module : manager.modules()) {
            if (module.isEnabled() && module instanceof ClientModule client) {
                client.onTick(mc);
            }
        }
    }

    private void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.hideGui) {
            HudRenderer.render(event.getGuiGraphics(), mc, hud);
        }
    }

    private void onComputeFov(ViewportEvent.ComputeFov event) {
        if (zoom.isEnabled()) {
            event.setFOV((float) (event.getFOV() / zoom.factor()));
        }
    }
}
