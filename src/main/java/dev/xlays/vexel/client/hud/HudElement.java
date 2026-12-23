package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.Configurable;
import dev.xlays.vexel.module.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** A piece of on-screen information. Managed separately from modules. */
public abstract class HudElement implements Configurable {
    public enum Anchor { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    private final String name;
    private final String description;
    private final Anchor anchor;
    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;

    protected HudElement(String name, String description, Anchor anchor, boolean enabledByDefault) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.anchor = Objects.requireNonNull(anchor, "anchor");
        this.enabled = enabledByDefault;
    }

    @Override
    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final Anchor anchor() {
        return anchor;
    }

    @Override
    public final boolean isEnabled() {
        return enabled;
    }

    @Override
    public final void setEnabled(boolean value) {
        enabled = value;
    }

    public final void toggle() {
        enabled = !enabled;
    }

    @Override
    public final List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }

    protected final <S extends Setting> S add(S setting) {
        settings.add(Objects.requireNonNull(setting, "setting"));
        return setting;
    }

    /** Text lines to draw at this element's anchor. Return an empty list when there is nothing to show. */
    public abstract List<String> lines(Minecraft mc);

    /** Custom drawing (item icons and the like), called every frame while the element is enabled. */
    public void draw(GuiGraphics graphics, Minecraft mc, int width, int height) {
    }
}
