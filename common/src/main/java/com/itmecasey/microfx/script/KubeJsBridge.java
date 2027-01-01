package com.itmecasey.microfx.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

/**
 * KubeJS support without compiling against it: when KubeJS is installed, a small client script is written once that
 * puts the same API in {@code global.MicroFX}. An existing file is never changed. Without KubeJS nothing happens.
 */
public final class KubeJsBridge {
    private static final Logger LOG = Logger.getLogger("microfx");
    /** What the KubeJS helper script reaches. */
    public static final ScriptApi API = new ScriptApi("KUBEJS");

    static final String SCRIPT = "// priority: 10000\n"
            + "// Written by MicroFX. This file is never overwritten.\n"
            + "global.MicroFX = Java.loadClass('com.itmecasey.microfx.script.KubeJsBridge').API\n"
            + "global.MicroFX.reset()\n";

    private KubeJsBridge() {
    }

    public static boolean install(Path gameDir) {
        try {
            Class.forName("dev.latvian.mods.kubejs.KubeJS", false, KubeJsBridge.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
        return writeHelper(gameDir);
    }

    static boolean writeHelper(Path gameDir) {
        Path file = gameDir.resolve("kubejs").resolve("client_scripts").resolve("microfx.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, SCRIPT, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            }
            return Files.isRegularFile(file);
        } catch (IOException e) {
            LOG.warning("MicroFX: could not write the KubeJS helper script: " + e);
            return false;
        }
    }
}
