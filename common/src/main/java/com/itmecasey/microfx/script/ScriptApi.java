package com.itmecasey.microfx.script;

import java.util.List;

/** The {@code MicroFX} global that scripts see. Each script scope gets its own, so a reload drops what it added. */
public final class ScriptApi {
    private final String type;

    public ScriptApi(String type) {
        this.type = type;
    }

    /** The effects that can be switched. */
    public List<String> effects() {
        return ScriptState.EFFECTS;
    }

    /** The names an item can be given. */
    public List<String> itemStyles() {
        return ScriptState.styles();
    }

    /** World effect particles alive right now. */
    public int liveParticles() {
        return ScriptState.liveParticles();
    }

    /** Whether an effect is on right now, from the settings and any script. */
    public boolean isEnabled(String effect) {
        return ScriptState.isEnabled(effect);
    }

    /** The style an item shows: a script's choice, else its own or its rarity's; null for none or an unknown item. */
    public String effectOf(String item) {
        return ScriptState.effectOf(item);
    }

    /** Drops everything set through this object's script type. */
    public void reset() {
        ScriptState.clear(type);
    }

    /** Switches an effect over the player's setting until the scripts reload. Nothing is saved. */
    public boolean setEnabled(String effect, boolean on) {
        return ScriptState.setEnabled(type, effect, on);
    }

    /** Gives an item ("namespace:path") one of {@link #itemStyles()}, or "none". */
    public boolean setItemEffect(String item, String style) {
        return ScriptState.setItemEffect(type, item, style);
    }

    /** Takes back what this script type set for an item. */
    public boolean clearItemEffect(String item) {
        return ScriptState.clearItemEffect(type, item);
    }

    /** What scripts set for an item, or null. */
    public String itemEffect(String item) {
        return ScriptState.itemEffect(item);
    }

    /** Listens for any world effect; return false to stop it this time. */
    public boolean on(String effect, ScriptState.Listener listener) {
        return ScriptState.on(type, effect, listener);
    }
}
