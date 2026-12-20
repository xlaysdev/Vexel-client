package dev.xlays.vexel.client;

import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.Module;
import dev.xlays.vexel.module.ModuleManager;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Click a module to toggle it. One column per category. */
public final class ModulesScreen extends Screen {
    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int TOP = 24;

    private final ModuleManager manager;
    private final Runnable onClosed;

    public ModulesScreen(ModuleManager manager, Runnable onClosed) {
        super(Component.literal("Vexel"));
        this.manager = manager;
        this.onClosed = onClosed;
    }

    @Override
    protected void init() {
        Category[] categories = Category.values();
        int columnWidth = BUTTON_WIDTH + GAP * 2;
        int startX = (width - columnWidth * categories.length) / 2 + GAP;
        for (int column = 0; column < categories.length; column++) {
            int x = startX + column * columnWidth;
            List<Module> modules = manager.modules(categories[column]);
            for (int row = 0; row < modules.size(); row++) {
                Module module = modules.get(row);
                int y = TOP + row * (BUTTON_HEIGHT + GAP);
                Button button = Button.builder(label(module), b -> {
                            if (!module.holdToActivate()) {
                                module.toggle();
                            }
                            b.setMessage(label(module));
                        })
                        .bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT)
                        .tooltip(Tooltip.create(Component.literal(module.description())))
                        .build();
                addRenderableWidget(button);
            }
        }
    }

    private static Component label(Module module) {
        if (module.holdToActivate()) {
            return Component.literal(module.name() + " (hold)");
        }
        return Component.literal(module.name() + ": " + (module.isEnabled() ? "ON" : "OFF"));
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
