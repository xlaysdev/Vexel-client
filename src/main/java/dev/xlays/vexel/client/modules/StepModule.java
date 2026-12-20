package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StepModule extends ClientModule {
    private static final double VANILLA_STEP_HEIGHT = 0.6;

    private final NumberSetting height = add(new NumberSetting("Height", 1.0, 0.6, 2.5));

    public StepModule() {
        super("Step", "Walk up blocks without jumping.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        setStepHeight(mc.player, height.get());
    }

    @Override
    protected void onDisable() {
        setStepHeight(Minecraft.getInstance().player, VANILLA_STEP_HEIGHT);
    }

    private static void setStepHeight(LocalPlayer player, double value) {
        if (player == null) {
            return;
        }
        AttributeInstance attribute = player.getAttribute(Attributes.STEP_HEIGHT);
        if (attribute != null && attribute.getBaseValue() != value) {
            attribute.setBaseValue(value);
        }
    }
}
