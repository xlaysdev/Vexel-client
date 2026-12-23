package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Changes the reach your client uses to pick entities. The server still checks the distance itself. */
public final class ReachModule extends ClientModule {
    private static final double VANILLA_ENTITY_REACH = 3.0;

    private final NumberSetting reach = add(new NumberSetting("Entity Reach", 4.0, 3.0, 6.0));

    public ReachModule() {
        super("Reach", "Longer entity interaction range.", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        set(mc.player, reach.get());
    }

    @Override
    protected void onDisable() {
        set(Minecraft.getInstance().player, VANILLA_ENTITY_REACH);
    }

    private static void set(LocalPlayer player, double value) {
        if (player == null) {
            return;
        }
        AttributeInstance attribute = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (attribute != null && attribute.getBaseValue() != value) {
            attribute.setBaseValue(value);
        }
    }
}
