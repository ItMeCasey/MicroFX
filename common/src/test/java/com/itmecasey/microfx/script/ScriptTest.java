package com.itmecasey.microfx.script;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.modjs.script.ExtraBindings;
import com.itmecasey.modjs.script.ScriptType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;

class ScriptTest {
    @AfterEach
    void forget() {
        for (ScriptType type : ScriptType.values()) {
            ScriptState.clear(type.name());
        }
        ExtraBindings.PROVIDERS.clear();
    }

    private static Object run(ScriptType type, String source) {
        assertTrue(ModJsBridge.install(ScriptTest.class.getClassLoader()));
        Context cx = Context.enter();
        try {
            ScriptableObject scope = cx.initStandardObjects();
            ExtraBindings.PROVIDERS.get(ExtraBindings.PROVIDERS.size() - 1).install(type, cx, scope);
            return Context.jsToJava(cx.evaluateString(scope, source, "test", 1, null), Object.class);
        } finally {
            Context.exit();
        }
    }

    @Test
    void clientScriptsSwitchEffectsGiveItemsEffectsAndCancel() {
        run(ScriptType.CLIENT, "MicroFX.setEnabled('cave_dust', false);"
                + "MicroFX.setItemEffect('minecraft:stick', 'item_fire');"
                + "MicroFX.on('redstone_sparks', function (e) { return e.x > 0; });");
        assertFalse(ScriptState.enabled("cave_dust", true));
        assertTrue(ScriptState.enabled("water_foam", true));
        assertEquals("item_fire", ScriptState.itemEffect("minecraft:stick"));
        assertTrue(ScriptState.allow("redstone_sparks", 1, 0, 0));
        assertFalse(ScriptState.allow("redstone_sparks", -1, 0, 0));
    }

    @Test
    void aReloadDropsWhatThatTypeAdded() {
        run(ScriptType.CLIENT, "MicroFX.setEnabled('cave_dust', false)");
        run(ScriptType.CLIENT, "1");
        assertTrue(ScriptState.enabled("cave_dust", true));
    }

    @Test
    void wrongNamesAndFailingListenersDoNoHarm() {
        run(ScriptType.CLIENT, "MicroFX.setEnabled('nope', false); MicroFX.setItemEffect('minecraft:stick', 'nope');"
                + "MicroFX.on('ground_dust', function () { throw new Error('boom'); });");
        assertNull(ScriptState.itemEffect("minecraft:stick"));
        assertTrue(ScriptState.allow("ground_dust", 0, 0, 0));
    }

    @Test
    void clientBeatsStartupReadsWorkAndABrokenListenerIsDropped() {
        ScriptState.readSources(effect -> true, item -> "rarity_rare");
        run(ScriptType.STARTUP, "MicroFX.setEnabled('water_foam', false)");
        assertEquals(false, run(ScriptType.CLIENT, "MicroFX.isEnabled('water_foam')"));
        run(ScriptType.CLIENT, "MicroFX.setEnabled('water_foam', true);"
                + "var n = 0; MicroFX.on('cave_dust', function () { n++; throw new Error('boom'); });");
        assertTrue(ScriptState.enabled("water_foam", false));
        assertTrue(ScriptState.allow("cave_dust", 0, 0, 0));
        assertTrue(ScriptState.allow("cave_dust", 0, 0, 0));
        assertEquals("rarity_rare", run(ScriptType.CLIENT, "MicroFX.effectOf('minecraft:stick')"));
    }

    @Test
    void readsAskedTooEarlyGiveNothingInsteadOfThrowing() {
        ScriptState.readSources(effect -> {
            throw new IllegalStateException("not loaded");
        }, item -> {
            throw new IllegalStateException("no world");
        });
        assertEquals(false, run(ScriptType.STARTUP, "MicroFX.isEnabled('cave_dust')"));
        assertEquals(true, run(ScriptType.STARTUP, "MicroFX.effectOf('minecraft:stick') == null"));
    }

    @Test
    void serverScriptsGetNothingAndWithoutModJsNothingHappens() {
        assertEquals("undefined", run(ScriptType.SERVER, "typeof MicroFX"));
        ClassLoader without = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("com.itmecasey.modjs")) {
                    throw new ClassNotFoundException(name);
                }
                return super.loadClass(name, resolve);
            }
        };
        assertFalse(ModJsBridge.install(without));
    }

    @Test
    void theKubeJsHelperIsWrittenOnceAndNeedsKubeJs(@TempDir Path game) throws IOException {
        assertFalse(KubeJsBridge.install(game));
        assertTrue(KubeJsBridge.writeHelper(game));
        Path file = game.resolve("kubejs/client_scripts/microfx.js");
        Files.writeString(file, "mine");
        assertTrue(KubeJsBridge.writeHelper(game));
        assertEquals("mine", Files.readString(file));
    }
}
