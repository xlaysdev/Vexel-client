package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.render.RenderContext;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** Flashes a border around hotbar slots that just received an item. */
public final class ItemHighlightModule extends ClientModule {
    private static final int SLOTS = 9;

    private final NumberSetting seconds = add(new NumberSetting("Seconds", 3, 1, 10));
    private final ItemStack[] previous = new ItemStack[SLOTS];
    private final long[] until = new long[SLOTS];

    public ItemHighlightModule() {
        super("ItemHighlight", "Highlights hotbar slots that just gained an item.", Category.RENDER);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack current = mc.player.getInventory().getItem(slot);
            ItemStack before = previous[slot];
            boolean changed = before == null
                    || before.getCount() != current.getCount()
                    || !ItemStack.isSameItemSameComponents(before, current);
            if (!changed) {
                continue;
            }
            if (before != null && !current.isEmpty()) {
                boolean gained = before.isEmpty()
                        || !ItemStack.isSameItemSameComponents(before, current)
                        || current.getCount() > before.getCount();
                if (gained) {
                    until[slot] = now + (long) (seconds.get() * 1000);
                }
            }
            previous[slot] = current.copy();
        }
    }

    @Override
    public void onRender(RenderContext ctx) {
        long now = System.currentTimeMillis();
        int left = ctx.width() / 2 - 91;
        int top = ctx.height() - 23;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (until[slot] > now) {
                int x = left + slot * 20;
                ctx.rect(x, top, x + 22, top + 22, 0xFF55FF55);
            }
        }
    }

    @Override
    protected void onDisable() {
        java.util.Arrays.fill(previous, null);
        java.util.Arrays.fill(until, 0L);
    }
}
