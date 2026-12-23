package dev.xlays.vexel.client;

import dev.xlays.vexel.Vexel;
import dev.xlays.vexel.client.hud.HudElement;
import dev.xlays.vexel.client.hud.HudElements;
import dev.xlays.vexel.client.hud.HudRenderer;
import dev.xlays.vexel.client.modules.AntiWebModule;
import dev.xlays.vexel.client.modules.AutoArmorModule;
import dev.xlays.vexel.client.modules.AutoEatModule;
import dev.xlays.vexel.client.modules.AutoFishModule;
import dev.xlays.vexel.client.modules.AutoJumpModule;
import dev.xlays.vexel.client.modules.AutoReplenishModule;
import dev.xlays.vexel.client.modules.ChestSwapModule;
import dev.xlays.vexel.client.modules.ElytraFlyModule;
import dev.xlays.vexel.client.modules.FastUseModule;
import dev.xlays.vexel.client.modules.GlideModule;
import dev.xlays.vexel.client.modules.NoFallModule;
import dev.xlays.vexel.client.modules.NoJumpDelayModule;
import dev.xlays.vexel.client.modules.ReachModule;
import dev.xlays.vexel.client.modules.SafeWalkModule;
import dev.xlays.vexel.client.modules.SpiderModule;
import dev.xlays.vexel.client.modules.StrafeModule;
import dev.xlays.vexel.client.modules.AmbienceModule;
import dev.xlays.vexel.client.modules.BetterTooltipsModule;
import dev.xlays.vexel.client.modules.BlockEspModule;
import dev.xlays.vexel.client.modules.BreadcrumbsModule;
import dev.xlays.vexel.client.modules.EntityEspModule;
import dev.xlays.vexel.client.modules.HoleEspModule;
import dev.xlays.vexel.client.modules.ItemHighlightModule;
import dev.xlays.vexel.client.modules.LogoutSpotsModule;
import dev.xlays.vexel.client.modules.StorageEspModule;
import dev.xlays.vexel.client.modules.TracersModule;
import dev.xlays.vexel.client.modules.TrajectoriesModule;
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
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.client.ui.MegaScreen;
import dev.xlays.vexel.module.ConfigStore;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import dev.xlays.vexel.module.Projection;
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
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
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
    private volatile double lastFov = 70.0;

    public VexelClient() {
        manager.register(new KillAuraModule());
        manager.register(new TriggerbotModule());
        manager.register(new ReachModule());

        manager.register(new FlyModule());
        manager.register(new SpeedModule());
        manager.register(new SprintModule());
        manager.register(new StepModule());
        manager.register(new FastClimbModule());
        manager.register(new ParkourModule());
        manager.register(new ReverseStepModule());
        manager.register(new AutoWalkModule());
        manager.register(new SpiderModule());
        manager.register(new GlideModule());
        manager.register(new AutoJumpModule());
        manager.register(new StrafeModule());
        manager.register(new SafeWalkModule());
        manager.register(new ElytraFlyModule());
        manager.register(new NoFallModule());
        manager.register(new NoJumpDelayModule());
        manager.register(new AntiWebModule());

        manager.register(new FullbrightModule());
        manager.register(zoom);
        manager.register(new EntityEspModule());
        manager.register(new StorageEspModule());
        manager.register(new BlockEspModule());
        manager.register(new HoleEspModule());
        manager.register(new TracersModule());
        manager.register(new TrajectoriesModule());
        manager.register(new BreadcrumbsModule());
        manager.register(new LogoutSpotsModule());
        manager.register(new ItemHighlightModule());
        manager.register(new BetterTooltipsModule());
        manager.register(new AmbienceModule());

        manager.register(new AutoRespawnModule());
        manager.register(new AutoFishModule());
        manager.register(new AutoTotemModule());
        manager.register(new AutoToolModule());
        manager.register(new AutoEatModule());
        manager.register(new AutoArmorModule());
        manager.register(new AutoReplenishModule());
        manager.register(new ChestSwapModule());
        manager.register(new FastUseModule());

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
        NeoForge.EVENT_BUS.addListener(this::onTooltip);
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
            mc.setScreen(new MegaScreen(manager, hud, this::save));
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
        if (mc.options.hideGui) {
            return;
        }
        renderWorldOverlays(event, mc);
        HudRenderer.render(event.getGuiGraphics(), mc, hud);
    }

    /** World overlays are projected from the first-person view only. */
    private void renderWorldOverlays(RenderGuiEvent.Post event, Minecraft mc) {
        if (mc.player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var eye = mc.player.getEyePosition(partial);
        Projection projection;
        try {
            projection = new Projection(eye.x, eye.y, eye.z, mc.player.getViewYRot(partial),
                    mc.player.getViewXRot(partial), lastFov, width, height);
        } catch (IllegalArgumentException e) {
            return;
        }
        RenderContext context = new RenderContext(event.getGuiGraphics(), mc, projection, partial, width, height);
        for (Module module : manager.modules()) {
            if (module.isEnabled() && module instanceof ClientModule client) {
                client.onRender(context);
            }
        }
    }

    private void onTooltip(ItemTooltipEvent event) {
        for (Module module : manager.modules()) {
            if (module.isEnabled() && module instanceof ClientModule client) {
                client.onTooltip(event);
            }
        }
    }

    private void onComputeFov(ViewportEvent.ComputeFov event) {
        if (zoom.isEnabled()) {
            event.setFOV((float) (event.getFOV() / zoom.factor()));
        }
        lastFov = event.getFOV();
    }
}
