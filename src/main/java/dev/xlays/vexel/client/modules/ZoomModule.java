package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;

/** Narrows the field of view. The FOV change is applied in {@code VexelClient}. */
public final class ZoomModule extends ClientModule {
    private final NumberSetting factor = add(new NumberSetting("Factor", 4.0, 1.5, 10.0));

    public ZoomModule() {
        super("Zoom", "Narrows the field of view.", Category.RENDER);
    }

    public double factor() {
        return factor.get();
    }
}
