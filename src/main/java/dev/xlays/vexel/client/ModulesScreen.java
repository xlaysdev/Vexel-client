package dev.xlays.vexel.client;

import dev.xlays.vexel.client.hud.HudElement;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Click a module or HUD element to toggle it. One column per category, plus one for the HUD. */
public final class ModulesScreen extends Screen {
    private static final int MAX_BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int TOP = 24;

    private final ModuleManager manager;
    private final List<HudElement> hud;
    private final Runnable onClosed;

    public ModulesScreen(ModuleManager manager, List<HudElement> hud, Runnable onClosed) {
        super(Component.literal("Vexel"));
        this.manager = manager;
        this.hud = hud;
        this.onClosed = onClosed;
    }

    @Override
    protected void init() {
        Category[] categories = Category.values();
        int columns = categories.length + 1;
        int buttonWidth = Math.min(MAX_BUTTON_WIDTH, (width - GAP * 2) / columns - GAP * 2);
        int columnWidth = buttonWidth + GAP * 2;
        int startX = (width - columnWidth * columns) / 2 + GAP;

        for (int column = 0; column < categories.length; column++) {
            List<Module> modules = manager.modules(categories[column]);
            for (int row = 0; row < modules.size(); row++) {
                Module module = modules.get(row);
                addToggle(startX + column * columnWidth, TOP + row * (BUTTON_HEIGHT + GAP), buttonWidth,
                        module.name(), module.description(), module::isEnabled, module::toggle);
            }
        }
        List<HudElement> elements = new ArrayList<>(hud);
        for (int row = 0; row < elements.size(); row++) {
            HudElement element = elements.get(row);
            addToggle(startX + categories.length * columnWidth, TOP + row * (BUTTON_HEIGHT + GAP), buttonWidth,
                    element.name(), element.description(), element::isEnabled, element::toggle);
        }
    }

    private void addToggle(int x, int y, int buttonWidth, String name, String description,
                           java.util.function.BooleanSupplier state, Runnable toggle) {
        Button button = Button.builder(label(name, state.getAsBoolean()), b -> {
                    toggle.run();
                    b.setMessage(label(name, state.getAsBoolean()));
                })
                .bounds(x, y, buttonWidth, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.literal(description)))
                .build();
        addRenderableWidget(button);
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        onClosed.run();
    }
}
