package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.util.Comparator;
import java.util.Locale;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** Watermark, enabled-module list and coordinates. */
public final class OverlayModule extends ClientModule {
    private static final int WHITE = 0xFFFFFFFF;
    private static final int ACCENT = 0xFF55FFFF;

    private final ModuleManager manager;
    private final BoolSetting watermark = add(new BoolSetting("Watermark", true));
    private final BoolSetting moduleList = add(new BoolSetting("Module List", true));
    private final BoolSetting coordinates = add(new BoolSetting("Coordinates", true));

    public OverlayModule(ModuleManager manager) {
        super("Overlay", "Watermark, active module list and coordinates.", Category.HUD, true, false);
        this.manager = manager;
    }

    @Override
    public void onRenderHud(GuiGraphics graphics, Minecraft mc) {
        Font font = mc.font;
        if (watermark.get()) {
            graphics.drawString(font, "Vexel", 4, 4, ACCENT, true);
        }
        if (moduleList.get()) {
            int width = mc.getWindow().getGuiScaledWidth();
            List<Module> active = manager.modules().stream()
                    .filter(m -> m.isEnabled() && m != this && m.category() != Category.HUD)
                    .sorted(Comparator.comparingInt((Module m) -> font.width(m.name())).reversed())
                    .toList();
            int y = 4;
            for (Module module : active) {
                String text = module.name();
                graphics.drawString(font, text, width - font.width(text) - 4, y, WHITE, true);
                y += font.lineHeight + 1;
            }
        }
        LocalPlayer player = mc.player;
        if (coordinates.get() && player != null) {
            String text = String.format(Locale.ROOT, "XYZ %.1f / %.1f / %.1f",
                    player.getX(), player.getY(), player.getZ());
            graphics.drawString(font, text, 4, mc.getWindow().getGuiScaledHeight() - font.lineHeight - 4, WHITE, true);
        }
    }
}
