package dev.xlays.vexel.client.hooks;

import dev.xlays.vexel.module.ClickCounter;

/** Click and reach measurements fed by the mouse event; read by HUD elements. Visual measurement only. */
public final class ClickStats {
    public static final ClickCounter LEFT = new ClickCounter();
    public static final ClickCounter RIGHT = new ClickCounter();
    /** Distance from your eyes to the entity you were aiming at when you last left-clicked, or -1. */
    public static volatile double lastReach = -1.0;

    private ClickStats() {
    }
}
