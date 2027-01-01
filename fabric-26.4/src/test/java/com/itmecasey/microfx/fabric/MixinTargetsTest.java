package com.itmecasey.microfx.fabric;

import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.Inject;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nothing else checks the mixins before a client starts: each injected method and accessed field must exist in this
 * Minecraft version with the types the mixin names.
 */
class MixinTargetsTest {
    private static final String MIXINS = "com.itmecasey.microfx.client.mixin.";

    @Test
    void targetsExist() throws Exception {
        check(MIXINS + "ClientLevelMixin", "net.minecraft.client.multiplayer.ClientLevel");
        check(MIXINS + "ParticleEngineMixin", "net.minecraft.client.particle.ParticleEngine");
        check(MIXINS + "ParticleAccessor", "net.minecraft.client.particle.Particle");
        check(MIXINS + "QuadParticleAccessor", "net.minecraft.client.particle.SingleQuadParticle");
        check("com.itmecasey.microfx.fabric.mixin.FirstPersonHandMixin", "net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer");
    }

    private static Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(name, false, MixinTargetsTest.class.getClassLoader());
    }

    private static void check(String mixin, String target) throws Exception {
        Class<?> into = load(target);
        int checked = 0;
        for (Method method : load(mixin).getDeclaredMethods()) {
            Inject inject = method.getAnnotation(Inject.class);
            Accessor accessor = method.getAnnotation(Accessor.class);
            if (inject != null) {
                Class<?>[] types = method.getParameterTypes();
                // Throws when the game has no such method; the last parameter is the callback.
                into.getDeclaredMethod(inject.method()[0], Arrays.copyOf(types, types.length - 1));
                checked++;
            } else if (accessor != null) {
                Class<?> type = method.getParameterCount() == 0 ? method.getReturnType() : method.getParameterTypes()[0];
                assertEquals(type, into.getDeclaredField(accessor.value()).getType(), mixin + " " + accessor.value());
                checked++;
            }
        }
        assertTrue(checked > 0, mixin);
    }
}
