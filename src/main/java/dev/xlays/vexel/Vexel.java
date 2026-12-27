package dev.xlays.vexel;

import com.mojang.logging.LogUtils;
import dev.xlays.vexel.client.VexelClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.slf4j.Logger;

/** Entry point. Loaded on the physical client only. */
@Mod(value = Vexel.MOD_ID, dist = Dist.CLIENT)
public final class Vexel {
    /** Must match mod_id in gradle.properties. */
    public static final String MOD_ID = "vexel";
    public static final Logger LOGGER = LogUtils.getLogger();

    private final ModContainer container;
    private VexelClient client;

    public Vexel(IEventBus modEventBus, ModContainer container) {
        this.container = container;
        modEventBus.addListener(this::onClientSetup);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        String modVersion = container.getModInfo().getVersion().toString();
        String minecraftVersion = ModList.get()
                .getModContainerById("minecraft")
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("unknown");
        LOGGER.info(VexelInfo.banner(container.getModInfo().getDisplayName(), modVersion, minecraftVersion));
        client = new VexelClient(modVersion);
    }
}
