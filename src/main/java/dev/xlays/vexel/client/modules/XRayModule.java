package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.client.hooks.Hooks;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.TextSetting;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws only the blocks in the list; every other block is skipped by the chunk renderer. Needs
 * the block-face mixin, and works best together with Fullbright because caves are dark.
 */
public final class XRayModule extends ClientModule implements Hooks.BlockFilter {
    private static final String DEFAULT_BLOCKS = String.join(",",
            "coal_ore", "deepslate_coal_ore", "iron_ore", "deepslate_iron_ore", "copper_ore", "deepslate_copper_ore",
            "gold_ore", "deepslate_gold_ore", "redstone_ore", "deepslate_redstone_ore", "lapis_ore",
            "deepslate_lapis_ore", "diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore",
            "nether_gold_ore", "nether_quartz_ore", "ancient_debris", "spawner", "chest", "ender_chest");

    private final TextSetting blocks = add(new TextSetting("Blocks", DEFAULT_BLOCKS));
    private final Map<Block, Boolean> cache = new ConcurrentHashMap<>();
    private volatile Set<String> wanted = Set.of();
    private String parsedFor;

    public XRayModule() {
        super("XRay", "Shows only the listed blocks (ores and chests by default).", Category.RENDER);
    }

    @Override
    protected void onEnable() {
        parse(blocks.get());
        Hooks.xray = this;
        rebuildChunks();
    }

    @Override
    protected void onDisable() {
        if (Hooks.xray == this) {
            Hooks.xray = null;
        }
        rebuildChunks();
    }

    @Override
    public void onTick(Minecraft mc) {
        if (!blocks.get().equals(parsedFor)) {
            parse(blocks.get());
            rebuildChunks();
        }
    }

    private void parse(String text) {
        Set<String> ids = new HashSet<>();
        for (String id : text.split(",")) {
            String trimmed = id.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) {
                ids.add(trimmed.contains(":") ? trimmed : "minecraft:" + trimmed);
            }
        }
        wanted = ids;
        parsedFor = text;
        cache.clear();
    }

    private static void rebuildChunks() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            mc.levelRenderer.allChanged();
        }
    }

    @Override
    public boolean visible(BlockState state) {
        return cache.computeIfAbsent(state.getBlock(),
                block -> wanted.contains(BuiltInRegistries.BLOCK.getKey(block).toString()));
    }
}
