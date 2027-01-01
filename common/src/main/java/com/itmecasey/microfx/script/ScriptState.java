package com.itmecasey.microfx.script;

import com.itmecasey.microfx.core.aura.AuraStyle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.logging.Logger;

/**
 * What scripts have changed, kept per script type so that a reload drops only that type's changes. The effects ask
 * here; with no scripts every question is answered without allocating. Client thread only, apart from registration.
 */
public final class ScriptState {
    private static final Logger LOG = Logger.getLogger("microfx");
    /** The effects that can be switched, by their settings section. */
    public static final List<String> EFFECTS = List.of("ground_dust", "redstone_sparks", "water_foam", "cave_dust",
            "waterfall_mist", "directional_debris", "item_effects");
    /** The effects a script can listen to and cancel. */
    public static final List<String> EVENTS = List.of("ground_dust", "redstone_sparks", "water_foam", "cave_dust",
            "waterfall_mist", "directional_debris");
    /** Who wins when two script types set the same thing: the one loaded for the client, then startup. */
    private static final String[] ORDER = {"CLIENT", "KUBEJS", "STARTUP"};
    /** An item override that means no effect at all. */
    public static final String NONE = "none";

    private static final Map<String, Layer> LAYERS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, AuraStyle> STYLES = new HashMap<>();
    private static volatile IntSupplier live = () -> 0;
    private static volatile Predicate<String> settings = effect -> false;
    private static volatile UnaryOperator<String> items = item -> null;
    private static volatile boolean itemOverrides;

    static {
        for (AuraStyle style : AuraStyle.values()) {
            STYLES.put(style.key(), style);
        }
    }

    private ScriptState() {
    }

    /** What an event listener is told. Returning false from the listener stops that effect this time. */
    public static final class FxEvent {
        public final String effect;
        public final double x, y, z;

        FxEvent(String effect, double x, double y, double z) {
            this.effect = effect;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    @FunctionalInterface
    public interface Listener {
        Object handle(FxEvent event);
    }

    private static final class Layer {
        final Map<String, Boolean> enabled = new HashMap<>();
        final Map<String, String> items = new HashMap<>();
        final Map<String, List<Listener>> listeners = new HashMap<>();
    }

    private static Layer layer(String type) {
        return LAYERS.computeIfAbsent(type, key -> new Layer());
    }

    /** Forgets everything one script type registered; called when its scripts reload. */
    public static synchronized void clear(String type) {
        LAYERS.remove(type);
        countItems();
    }

    private static void countItems() {
        boolean any = false;
        for (Layer layer : LAYERS.values()) {
            any |= !layer.items.isEmpty();
        }
        itemOverrides = any;
    }

    public static void liveSource(IntSupplier source) {
        live = source;
    }

    /** Where reads come from: the player's settings by effect, and the effect an item id ends up with. */
    public static void readSources(Predicate<String> enabled, UnaryOperator<String> itemStyle) {
        settings = enabled;
        items = itemStyle;
    }

    static boolean isEnabled(String effect) {
        if (!EFFECTS.contains(effect)) {
            return false;
        }
        boolean configured = false;
        try {
            configured = settings.test(effect);
        } catch (RuntimeException e) {
            // The settings are not loaded yet, as when startup scripts run.
        }
        return enabled(effect, configured);
    }

    static String effectOf(String item) {
        String chosen = itemEffect(item);
        if (chosen != null) {
            return chosen;
        }
        try {
            return items.apply(item);
        } catch (RuntimeException e) {
            // Item stacks cannot be made before a world is loaded.
            return null;
        }
    }

    static int liveParticles() {
        return live.getAsInt();
    }

    static synchronized boolean setEnabled(String type, String effect, boolean on) {
        if (!EFFECTS.contains(effect)) {
            LOG.warning("MicroFX script: unknown effect " + effect);
            return false;
        }
        layer(type).enabled.put(effect, on);
        return true;
    }

    /** What a script set, or else the player's own setting. */
    public static boolean enabled(String effect, boolean configured) {
        if (LAYERS.isEmpty()) {
            return configured;
        }
        for (String type : ORDER) {
            Layer layer = LAYERS.get(type);
            if (layer == null) {
                continue;
            }
            Boolean on = layer.enabled.get(effect);
            if (on != null) {
                return on;
            }
        }
        return configured;
    }

    static synchronized boolean setItemEffect(String type, String item, String style) {
        if (item == null || item.indexOf(':') < 0 || !NONE.equals(style) && style(style) == null) {
            LOG.warning("MicroFX script: unknown item effect " + item + " -> " + style);
            return false;
        }
        layer(type).items.put(item, style);
        itemOverrides = true;
        return true;
    }

    static synchronized boolean clearItemEffect(String type, String item) {
        boolean removed = layer(type).items.remove(item) != null;
        countItems();
        return removed;
    }

    public static boolean hasItemOverrides() {
        return itemOverrides;
    }

    /** The script's choice for an item id: a style's name, {@link #NONE}, or null when no script chose. */
    public static String itemEffect(String item) {
        for (String type : ORDER) {
            Layer layer = LAYERS.get(type);
            String style = layer == null ? null : layer.items.get(item);
            if (style != null) {
                return style;
            }
        }
        return null;
    }

    public static AuraStyle style(String name) {
        return STYLES.get(name);
    }

    static List<String> styles() {
        List<String> names = new ArrayList<>();
        for (AuraStyle style : AuraStyle.values()) {
            names.add(style.key());
        }
        return names;
    }

    static synchronized boolean on(String type, String effect, Listener listener) {
        if (!EVENTS.contains(effect) || listener == null) {
            LOG.warning("MicroFX script: unknown event " + effect);
            return false;
        }
        layer(type).listeners.computeIfAbsent(effect, key -> new java.util.concurrent.CopyOnWriteArrayList<>())
                .add(listener);
        return true;
    }

    /** Asks the listeners whether an effect may play at a place. A listener that fails is logged and ignored. */
    public static boolean allow(String effect, double x, double y, double z) {
        if (LAYERS.isEmpty()) {
            return true;
        }
        FxEvent event = null;
        boolean allowed = true;
        for (Layer layer : LAYERS.values()) {
            List<Listener> found = layer.listeners.get(effect);
            if (found == null) {
                continue;
            }
            for (Listener listener : found) {
                if (event == null) {
                    event = new FxEvent(effect, x, y, z);
                }
                try {
                    if (Boolean.FALSE.equals(listener.handle(event))) {
                        allowed = false;
                    }
                } catch (VirtualMachineError e) {
                    if (!(e instanceof StackOverflowError)) {
                        throw e;
                    }
                    drop(found, listener, effect, e);
                } catch (Throwable e) {
                    // Also ModJS's time limit, which is an Error.
                    drop(found, listener, effect, e);
                }
            }
        }
        return allowed;
    }

    /** A listener that failed is not asked again, so that it is logged once and not every tick. */
    private static void drop(List<Listener> from, Listener listener, String effect, Throwable why) {
        from.remove(listener);
        LOG.warning("MicroFX script: a " + effect + " listener failed and was removed: " + why);
    }
}
