package com.itmecasey.microfx.core;

import com.itmecasey.microfx.core.aura.Aura;
import com.itmecasey.microfx.core.aura.AuraCatalog;
import com.itmecasey.microfx.core.aura.AuraStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuraTest {
    @Test
    void everyEffectStaysNearItsItem() {
        Aura.Sample sample = new Aura.Sample();
        for (AuraStyle style : AuraStyle.values()) {
            float seen = 0;
            for (int t = 0; t < 400; t++) {
                for (int i = 0; i < style.count; i++) {
                    Aura.sample(style, i, style.count, t, 5, 0x112233, sample);
                    seen = Math.max(seen, sample.alpha);
                    assertTrue(sample.alpha <= 1.0001f && sample.size >= 0 && sample.size <= 1.0001f, style.name());
                    assertTrue(sample.letter < 26 && (sample.letter >= 0) == (style == AuraStyle.BOOK), style.name());
                    if (sample.alpha > 0.02f) {
                        assertTrue(Math.abs(sample.x) < 5 && Math.abs(sample.y) < 5 && Math.abs(sample.z) < 5, style.name());
                    }
                }
            }
            assertTrue(seen > 0.4f, style + " never shows");
        }
    }

    @Test
    void theCatalogKnowsVanillaItemsOnly() {
        assertEquals(AuraStyle.BOOK, AuraCatalog.of("minecraft", "enchanted_book"));
        assertEquals(AuraStyle.SOUL_FIRE, AuraCatalog.of("minecraft", "soul_torch"));
        assertNotNull(AuraCatalog.of("minecraft", "totem_of_undying"));
        assertNull(AuraCatalog.of("minecraft", "stone"));
        assertNull(AuraCatalog.of("other", "torch"));
    }
}
