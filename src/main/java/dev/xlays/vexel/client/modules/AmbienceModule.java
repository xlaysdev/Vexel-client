package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;

/** Client-side weather control. Time of day is not changed. */
public final class AmbienceModule extends ClientModule {
    private final BoolSetting noRain = add(new BoolSetting("No Rain", true));
    private final BoolSetting noThunder = add(new BoolSetting("No Thunder", true));

    public AmbienceModule() {
        super("Ambience", "Removes rain and thunder visuals.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        if (noRain.get()) {
            mc.level.setRainLevel(0.0f);
        }
        if (noThunder.get()) {
            mc.level.setThunderLevel(0.0f);
        }
    }
}
