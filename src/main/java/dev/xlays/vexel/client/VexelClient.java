package dev.xlays.vexel.client;

import dev.xlays.vexel.Vexel;
import dev.xlays.vexel.client.hooks.Hooks;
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
import dev.xlays.vexel.client.modules.AntiAfkModule;
import dev.xlays.vexel.client.modules.FastBreakModule;
import dev.xlays.vexel.client.modules.FlagModules;
import dev.xlays.vexel.client.modules.FreeLookModule;
import dev.xlays.vexel.client.modules.FreecamModule;
import dev.xlays.vexel.client.modules.GlowModule;
import dev.xlays.vexel.client.modules.HighJumpModule;
import dev.xlays.vexel.client.modules.InventoryMoveModule;
import dev.xlays.vexel.client.modules.JesusModule;
import dev.xlays.vexel.client.modules.JetpackModule;
import dev.xlays.vexel.client.modules.NukerModule;
import dev.xlays.vexel.client.modules.ScaffoldModule;
import dev.xlays.vexel.client.modules.SneakModule;
import dev.xlays.vexel.client.modules.XRayModule;
import dev.xlays.vexel.client.modules.AmbienceModule;
import dev.xlays.vexel.client.modules.BetterTooltipsModule;
import dev.xlays.vexel.client.modules.BlockEspModule;
import dev.xlays.vexel.client.modules.BreadcrumbsModule;
import dev.xlays.vexel.client.modules.EntityEspModule;
import dev.xlays.vexel.client.modules.HoleEspModule;
import dev.xlays.vexel.client.modules.ItemHighlightModule;
import dev.xlays.vexel.client.modules.LogoutSpotsModule;
import dev.xlays.vexel.client.modules.StorageEspModule;
import dev.xlays.vexel.client.modules.StructureFinderModule;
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
import dev.xlays.vexel.client.ui.ClickGuiScreen;
import dev.xlays.vexel.module.ConfigStore;
import dev.xlays.vexel.module.Configurable;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import dev.xlays.vexel.module.ModuleProfiler;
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
import dev.xlays.vexel.client.hooks.ClickStats;
import dev.xlays.vexel.client.hud.HudStyle;
import dev.xlays.vexel.client.modules.AutoGgModule;
import dev.xlays.vexel.client.modules.JaronaModule;
import dev.xlays.vexel.client.modules.AutoReconnectModule;
import dev.xlays.vexel.client.modules.AutoSellModule;
import dev.xlays.vexel.client.modules.AutoSortModule;
import dev.xlays.vexel.client.modules.ChatTimestampModule;
import dev.xlays.vexel.client.modules.InventoryManagerModule;
import dev.xlays.vexel.client.modules.ScreenshotManagerModule;
import dev.xlays.vexel.module.GuiState;
import dev.xlays.vexel.module.KeyNames;
import dev.xlays.vexel.module.LegacyConfig;
import dev.xlays.vexel.module.ProfileManager;
import java.util.ArrayList;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ScreenshotEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Owns the module list and the HUD elements and connects them to the game's events.
 * The only key the client reads is the one that opens the menu; modules have no keybinds.
 */
public final class VexelClient {
    private static final int MENU_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

    private final ModuleManager manager = new ModuleManager();
    private final List<HudElement> hud;
    private final Path configDir = FMLPaths.CONFIGDIR.get().resolve("vexel");
    private final Path guiFile = configDir.resolve("gui.json");
    private final HudStyle hudStyle = new HudStyle();
    private final ProfileManager profiles;
    private final GuiState guiState;
    /** Enabled modules only, rebuilt when one is toggled, so per-tick and per-frame loops skip the rest. */
    private volatile ClientModule[] active = new ClientModule[0];
    private volatile ClientModule[] tickers = new ClientModule[0];
    private volatile ClientModule[] renderers = new ClientModule[0];
    private final ZoomModule zoom = new ZoomModule();
    private volatile double lastFov = 70.0;

    public VexelClient(String version) {
        Updater.check(version);
        manager.register(new KillAuraModule());
        manager.register(new TriggerbotModule());
        manager.register(new ReachModule());
        manager.register(new FlagModules.Velocity());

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
        manager.register(new FlagModules.NoSlow());
        manager.register(new InventoryMoveModule());
        manager.register(new JesusModule());
        manager.register(new HighJumpModule());
        manager.register(new JetpackModule());

        manager.register(new FullbrightModule());
        manager.register(zoom);
        manager.register(new FreecamModule());
        manager.register(new FreeLookModule());
        manager.register(new XRayModule());
        manager.register(new GlowModule());
        manager.register(new FlagModules.NoHurtCam());
        manager.register(new EntityEspModule());
        manager.register(new StorageEspModule());
        manager.register(new StructureFinderModule());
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
        manager.register(new AutoGgModule());
        manager.register(new JaronaModule());
        manager.register(new AutoReconnectModule());
        manager.register(new ChatTimestampModule());
        manager.register(new ScreenshotManagerModule());
        manager.register(new AutoFishModule());
        manager.register(new AntiAfkModule());
        manager.register(new AutoTotemModule());
        manager.register(new AutoToolModule());
        manager.register(new AutoEatModule());
        manager.register(new AutoArmorModule());
        manager.register(new AutoReplenishModule());
        manager.register(new AutoSortModule());
        manager.register(new AutoSellModule());
        manager.register(new InventoryManagerModule());
        manager.register(new ChestSwapModule());
        manager.register(new FastUseModule());
        manager.register(new SneakModule());

        manager.register(new AutoMineModule());
        manager.register(new ScaffoldModule());
        manager.register(new NukerModule());
        manager.register(new FastBreakModule());

        hud = HudElements.createAll(manager, hudStyle, version);
        List<Configurable> hudConfig = hudConfigurables();
        profiles = new ProfileManager(configDir, manager.modules(), hudConfig);
        guiState = GuiState.load(guiFile);
        loadConfig(hudConfig);
        rebuildActive();
        manager.addToggleListener(m -> rebuildActive());

        NeoForge.EVENT_BUS.addListener(this::onKey);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onRenderGui);
        NeoForge.EVENT_BUS.addListener(this::onComputeFov);
        NeoForge.EVENT_BUS.addListener(this::onTooltip);
        NeoForge.EVENT_BUS.addListener(this::onMouse);
        NeoForge.EVENT_BUS.addListener(this::onChat);
        NeoForge.EVENT_BUS.addListener(this::onScreenRender);
        NeoForge.EVENT_BUS.addListener(this::onScreenshot);
    }

    private List<Configurable> hudConfigurables() {
        List<Configurable> all = new ArrayList<>(hud.size() + 1);
        all.add(hudStyle);
        all.addAll(hud);
        return all;
    }

    private void loadConfig(List<Configurable> hudConfig) {
        try {
            profiles.readActive();
            ConfigStore.Result result = profiles.load(profiles.active());
            if (result == ConfigStore.Result.MISSING) {
                // First start with this version: carry over the old properties file if there is one.
                Path legacy = FMLPaths.CONFIGDIR.get().resolve("vexel.properties");
                if (LegacyConfig.load(legacy, manager.modules(), hudConfig)) {
                    Vexel.LOGGER.info("Imported settings from {}", legacy);
                }
                profiles.saveActive();
            } else if (result != ConfigStore.Result.LOADED) {
                Vexel.LOGGER.warn("Profile {}: {}", profiles.active(), result);
            }
        } catch (IOException | RuntimeException e) {
            Vexel.LOGGER.warn("Could not read the Vexel config: {}", e.toString());
        }
    }

    private void rebuildActive() {
        List<ClientModule> list = new ArrayList<>();
        for (Module module : manager.modules()) {
            if (module.isEnabled() && module instanceof ClientModule client) {
                list.add(client);
            }
        }
        active = list.toArray(new ClientModule[0]);
        tickers = list.stream().filter(ClientModule::ticks).toArray(ClientModule[]::new);
        renderers = list.stream().filter(ClientModule::rendersOverlay).toArray(ClientModule[]::new);
    }

    private void save() {
        try {
            profiles.saveActive();
        } catch (IOException e) {
            Vexel.LOGGER.warn("Could not write the Vexel config: {}", e.toString());
        }
    }

    private void onKey(InputEvent.Key event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) {
            return;
        }
        int key = event.getKey();
        if (key == MENU_KEY) {
            mc.setScreen(new ClickGuiScreen(manager, hud, hudStyle, profiles, guiState, guiFile, this::save));
            return;
        }
        if (mc.player == null) {
            return;
        }
        for (Module module : manager.modules()) {
            if (KeyNames.fires(module.keybind(), key)) {
                module.toggle();
            }
        }
    }

    private void onMouse(InputEvent.MouseButton.Pre event) {
        if (event.getAction() != GLFW.GLFW_PRESS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (event.getButton() == 0) {
            ClickStats.LEFT.record(now);
            if (mc.hitResult instanceof EntityHitResult hit) {
                ClickStats.lastReach = mc.player.getEyePosition().distanceTo(hit.getLocation());
            }
        } else if (event.getButton() == 1) {
            ClickStats.RIGHT.record(now);
        }
    }

    private void onScreenRender(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen)) {
            return;
        }
        for (ClientModule module : active) {
            if (module instanceof AutoReconnectModule reconnect && reconnect.status() != null) {
                Minecraft mc = Minecraft.getInstance();
                event.getGuiGraphics().drawCenteredString(mc.font, reconnect.status(),
                        event.getScreen().width / 2, 8, 0xFF55FFFF);
            }
        }
    }

    private void onChat(ClientChatReceivedEvent event) {
        for (ClientModule module : active) {
            module.onChat(event);
        }
    }

    private void onScreenshot(ScreenshotEvent event) {
        for (ClientModule module : active) {
            module.onScreenshot(event);
        }
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (Updater.takeChatNotice() && Updater.remote() != null) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "[Vexel] Update available: build " + Updater.remote().build() + " (you have " + Updater.current()
                            + "). Open the menu (Right Shift) and press Update."), false);
        }
        boolean profile = ModuleProfiler.enabled();
        for (ClientModule module : tickers) {
            long t0 = profile ? System.nanoTime() : 0L;
            module.onTick(mc);
            if (profile) {
                ModuleProfiler.record(module.name(), false, System.nanoTime() - t0);
            }
        }
    }

    private void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) {
            return;
        }
        renderWorldOverlays(event, mc);
        long t0 = ModuleProfiler.enabled() ? System.nanoTime() : 0L;
        HudRenderer.render(event.getGuiGraphics(), mc, hud, hudStyle);
        if (t0 != 0L) {
            ModuleProfiler.record("(HUD)", true, System.nanoTime() - t0);
        }
    }

    /** World overlays follow the Freecam / Free Look camera when one is active, otherwise first person only. */
    private void renderWorldOverlays(RenderGuiEvent.Post event, Minecraft mc) {
        if (mc.player == null || mc.level == null || renderers.length == 0) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Hooks.CameraSource source = Hooks.camera;
        Hooks.CameraState camera = source == null ? null : source.state(partial);
        if (camera == null && !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        var position = camera != null && camera.position() != null ? camera.position() : mc.player.getEyePosition(partial);
        float yaw = camera != null ? camera.yaw() : mc.player.getViewYRot(partial);
        float pitch = camera != null ? camera.pitch() : mc.player.getViewXRot(partial);
        Projection projection;
        try {
            projection = new Projection(position.x, position.y, position.z, yaw, pitch, lastFov, width, height);
        } catch (IllegalArgumentException e) {
            return;
        }
        RenderContext context = new RenderContext(event.getGuiGraphics(), mc, projection, partial, width, height);
        boolean profile = ModuleProfiler.enabled();
        for (ClientModule module : renderers) {
            long t0 = profile ? System.nanoTime() : 0L;
            module.onRender(context);
            if (profile) {
                ModuleProfiler.record(module.name(), true, System.nanoTime() - t0);
            }
        }
    }

    private void onTooltip(ItemTooltipEvent event) {
        for (ClientModule module : active) {
            module.onTooltip(event);
        }
    }

    private void onComputeFov(ViewportEvent.ComputeFov event) {
        if (zoom.isEnabled()) {
            event.setFOV((float) (event.getFOV() / zoom.factor()));
        }
        lastFov = event.getFOV();
    }
}
