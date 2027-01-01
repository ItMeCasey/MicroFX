package com.itmecasey.modjs.script;

import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;

/** A stand-in for ModJS's interface, so the bridge can be tested without ModJS. */
@FunctionalInterface
public interface BindingProvider {
    void install(ScriptType type, Context cx, ScriptableObject scope);
}
