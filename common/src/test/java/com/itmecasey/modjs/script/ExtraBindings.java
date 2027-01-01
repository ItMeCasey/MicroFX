package com.itmecasey.modjs.script;

import java.util.ArrayList;
import java.util.List;

public final class ExtraBindings {
    public static final List<BindingProvider> PROVIDERS = new ArrayList<>();

    public static void register(BindingProvider provider) {
        PROVIDERS.add(provider);
    }
}
