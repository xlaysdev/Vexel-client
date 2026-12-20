package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;

/** Narrows the field of view while its key is held. The FOV change is applied in {@code VexelClient}. */
public final class ZoomModule extends ClientModule {
    private final NumberSetting factor = add(new NumberSetting("Factor", 4.0, 1.5, 10.0));

    public ZoomModule() {
        super("Zoom", "Hold the key to zoom in.", Category.RENDER, false, true);
        setKeyCode(67); // C
    }

    public double factor() {
        return factor.get();
    }
}
