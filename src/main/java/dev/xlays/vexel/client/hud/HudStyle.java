package dev.xlays.vexel.client.hud;

import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Configurable;
import dev.xlays.vexel.module.ModeSetting;
import dev.xlays.vexel.module.NumberSetting;
import dev.xlays.vexel.module.Setting;
import dev.xlays.vexel.module.TextSetting;
import dev.xlays.vexel.module.ThemeColors;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Look shared by every HUD element: theme, text color mode, background, font and watermark text. */
public final class HudStyle implements Configurable {
    public static final String[] FONTS = {"Default", "Uniform", "Illager", "Custom"};

    private final List<Setting> settings = new ArrayList<>();
    public final ModeSetting theme = add(new ModeSetting("Theme", "Vexel", ThemeColors.labels()));
    public final ModeSetting textColor = add(new ModeSetting("Text Color", "Gradient", "Gradient", "Accent", "White"));
    public final ModeSetting background = add(new ModeSetting("Background", "Dim", "None", "Dim", "Solid"));
    public final BoolSetting shadow = add(new BoolSetting("Text Shadow", true));
    public final BoolSetting sideBar = add(new BoolSetting("List Side Bar", true));
    public final NumberSetting animSpeed = add(new NumberSetting("Animation Speed", 12, 2, 40));
    public final ModeSetting font = add(new ModeSetting("Font", "Default", FONTS));
    public final TextSetting customFont = add(new TextSetting("Custom Font Id", "minecraft:default"));
    public final TextSetting watermark = add(new TextSetting("Watermark Text", "Vexel"));
    public final BoolSetting watermarkVersion = add(new BoolSetting("Watermark Version", false));

    private <S extends Setting> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public ThemeColors themeColors() {
        return ThemeColors.byLabel(theme.get());
    }

    @Override
    public String name() {
        return "HUD Style";
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void setEnabled(boolean enabled) {
        // always on
    }

    @Override
    public List<Setting> settings() {
        return Collections.unmodifiableList(settings);
    }
}
