package com.itmecasey.microfx.script;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.logging.Logger;

/**
 * Gives ModJS client and startup scripts the {@code MicroFX} global. ModJS is optional, so everything goes through
 * reflection. Server scripts get nothing: MicroFX only exists on the client. Without ModJS nothing happens.
 */
public final class ModJsBridge {
    private static final Logger LOG = Logger.getLogger("microfx");

    private ModJsBridge() {
    }

    private static boolean installed;

    /** Registers once, however many entry points ask. */
    public static synchronized boolean install() {
        if (!installed) {
            installed = install(ModJsBridge.class.getClassLoader());
        }
        return installed;
    }

    static boolean install(ClassLoader loader) {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider", true, loader);
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings", true, loader);
            Class<?> context = Class.forName("org.mozilla.javascript.Context", true, loader);
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable", true, loader);
            Class<?> object = Class.forName("org.mozilla.javascript.ScriptableObject", true, loader);
            Method toJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = object.getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    if (!"SERVER".equals(type)) {
                        ScriptState.clear(type);
                        put.invoke(null, args[2], "MicroFX", toJs.invoke(null, new ScriptApi(type), args[2]));
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "MicroFX binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            extra.getMethod("register", provider)
                    .invoke(null, Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler));
            LOG.info("MicroFX: ModJS client scripts can use the MicroFX global");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warning("MicroFX: could not add the MicroFX global to ModJS: " + e);
            return false;
        }
    }
}
