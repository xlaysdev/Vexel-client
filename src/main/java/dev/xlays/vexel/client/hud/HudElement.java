package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.Configurable;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.Setting;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A piece of on-screen information, managed separately from modules. Text elements return lines;
 * block elements (item icons, key squares, the animated module list) draw themselves in a box of
 * the size they report. Position = screen corner (anchor) + stacking + the user's drag offset.
 */
public abstract class HudElement implements Configurable {
    public enum Anchor { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

    private final String name;
    private final String description;
    private final Anchor anchor;
    private final List<Setting> settings = new ArrayList<>();
    private final NumberSetting offsetX = add(new NumberSetting("Offset X", 0, -4000, 4000).hide());
    private final NumberSetting offsetY = add(new NumberSetting("Offset Y", 0, -4000, 4000).hide());
    private boolean enabled;

    // Filled in by HudRenderer; read by the layout editor.
    int boundsX;
    int boundsY;
    int boundsW;
    int boundsH;
    boolean placed;
    List<String> cachedLines = List.of();
    int[] cachedWidths = new int[0];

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

    public final int offsetX() {
        return offsetX.getInt();
    }

    public final int offsetY() {
        return offsetY.getInt();
    }

    public final void setOffset(int x, int y) {
        offsetX.set(x);
        offsetY.set(y);
    }

    public final boolean isPlaced() {
        return placed;
    }

    public final int boundsX() {
        return boundsX;
    }

    public final int boundsY() {
        return boundsY;
    }

    public final int boundsW() {
        return boundsW;
    }

    public final int boundsH() {
        return boundsH;
    }

    /** Text lines for text elements. Return an empty list when there is nothing to show. */
    public abstract List<String> lines(Minecraft mc);

    /** True for elements that draw their own box instead of text lines. */
    public boolean isBlock() {
        return false;
    }

    /** Size of the box for block elements. Called about ten times a second. */
    public int blockWidth(Minecraft mc, HudStyle style) {
        return 0;
    }

    public int blockHeight(Minecraft mc, HudStyle style) {
        return 0;
    }

    /** Draws a block element with its top-left corner at (x, y). Called every frame while enabled. */
    public void drawBlock(GuiGraphics graphics, Minecraft mc, HudStyle style, int x, int y, float dtSeconds) {
    }
}
