package com.diabolical.defaultgamerules;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.gui.components.AbstractWidget;

/**
 * Tracks the actual Mods-menu widget when it is registered with a title or
 * pause screen. Weak keys avoid retaining widgets after their screens close.
 */
public final class ModsButtonTracker {
    private static final Set<AbstractWidget> TRACKED =
            Collections.newSetFromMap(new WeakHashMap<>());

    private ModsButtonTracker() {}

    public static synchronized void register(AbstractWidget widget) {
        TRACKED.add(widget);
    }

    public static synchronized boolean isTracked(AbstractWidget widget) {
        return TRACKED.contains(widget);
    }
}
