package com.itmecasey.microfx.core;

import com.itmecasey.microfx.core.cull.Culler;
import com.itmecasey.microfx.core.effect.CaveDustEffect;
import com.itmecasey.microfx.core.effect.ClientMicroEffect;
import com.itmecasey.microfx.core.effect.DebrisBias;
import com.itmecasey.microfx.core.effect.DustEffect;
import com.itmecasey.microfx.core.effect.FoamEffect;
import com.itmecasey.microfx.core.effect.FxEngine;
import com.itmecasey.microfx.core.effect.SparkEffect;
import com.itmecasey.microfx.core.effect.WaterView;
import com.itmecasey.microfx.core.pool.Kind;
import com.itmecasey.microfx.core.pool.ParticlePool;
import com.itmecasey.microfx.core.pool.Priority;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreTest {
    private static boolean add(ParticlePool pool, Priority priority, int tag) {
        return pool.add(priority, Kind.DUST, tag, 0, 0, 0, 0, 0, 0, 1000);
    }

    private static String tags(ParticlePool pool, Priority priority) {
        StringBuilder out = new StringBuilder();
        for (int s = pool.first(priority); s != ParticlePool.NONE; s = pool.next(s)) {
            out.append((int) pool.x[s]).append(' ');
        }
        return out.toString().trim();
    }

    @Test
    void overflowEvictsOldestOfTheLowestPriority() {
        ParticlePool pool = new ParticlePool(4);
        add(pool, Priority.SPARK, 1);
        add(pool, Priority.FOAM, 2);
        add(pool, Priority.FOAM, 3);
        add(pool, Priority.DUST, 4);
        assertTrue(add(pool, Priority.DUST, 5));
        assertEquals("3", tags(pool, Priority.FOAM));
        assertTrue(add(pool, Priority.SPARK, 6));
        assertEquals("", tags(pool, Priority.FOAM));
        assertFalse(add(pool, Priority.FOAM, 7), "outranked by everything live");
        assertTrue(add(pool, Priority.SPARK, 8));
        assertEquals("5", tags(pool, Priority.DUST));
        assertEquals("1 6 8", tags(pool, Priority.SPARK));
        assertEquals(4, pool.size());
    }

    @Test
    void loweringTheLimitEvictsAndExpiryFreesSlots() {
        ParticlePool pool = new ParticlePool(4);
        for (int i = 0; i < 4; i++) {
            add(pool, Priority.DUST, i);
        }
        pool.limit(2);
        assertEquals("2 3", tags(pool, Priority.DUST));
        pool.limit(4);
        pool.add(Priority.SPARK, Kind.SPARK, 9, 0, 0, 0, 0, 0, 0, 1);
        pool.tick();
        assertEquals("", tags(pool, Priority.SPARK));
        assertEquals(2, pool.size());
    }

    @Test
    void spawnsPerTickAreClampedAndFollowTheParticlesSetting() {
        StubConfig config = new StubConfig();
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        int[] made = new int[1];
        ClientMicroEffect[] modules = {new ClientMicroEffect() {
            public String id() { return "flood"; }
            public void reset() { }
            public void tick(long time) {
                for (int i = 0; i < 100; i++) {
                    if (engine.spawn(config.groundDust(), Priority.DUST, Kind.DUST, 0, 0, 0, 0, 0, 0, 0, 1000)) {
                        made[0]++;
                    }
                }
            }
        }};
        engine.tick(FxEngine.Detail.ALL, 1, modules);
        assertEquals(32, made[0]);
        engine.tick(FxEngine.Detail.DECREASED, 2, modules);
        assertEquals(48, made[0]);
        engine.tick(FxEngine.Detail.MINIMAL, 3, modules);
        assertEquals(48, made[0]);
        assertEquals(0, engine.pool.size());
    }

    @Test
    void cullingChecksDistanceBeforeView() {
        int[] asked = new int[1];
        Culler culler = new Culler((x, y, z, r) -> {
            asked[0]++;
            return x < 10;
        });
        assertFalse(culler.visible(29, 0, 0, 28));
        assertEquals(0, asked[0]);
        assertFalse(culler.visible(20, 0, 0, 28));
        assertTrue(culler.visible(5, 0, 0, 28));
    }

    @Test
    void dustPuffsAtAStrideAndBurstsOnASharpStop() {
        FxEngine engine = new FxEngine(new StubConfig(), (x, y, z, r) -> true);
        DustEffect dust = new DustEffect(engine, new StubConfig().groundDust());
        ClientMicroEffect[] none = {};
        engine.tick(FxEngine.Detail.ALL, 1, none);
        dust.observe(7, 1, 0, 0, 0, 0.0, 0, 0, true, false, () -> -1);
        assertEquals(0, engine.pool.size(), "standing still");
        engine.tick(FxEngine.Detail.ALL, 2, none);
        dust.observe(7, 2, 0, 0, 0, 0.25, 0, 0, true, false, () -> -1);
        assertEquals(4, engine.pool.size(), "a stride");
        engine.tick(FxEngine.Detail.ALL, 3, none);
        dust.observe(7, 3, 0, 0, 0, 0.0, 0, 0, true, false, () -> -1);
        assertEquals(20, engine.pool.size(), "and a sharp stop");
    }

    @Test
    void sparksNeedTwoTogglesInsideTheWindow() {
        StubConfig config = new StubConfig();
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        SparkEffect sparks = new SparkEffect(engine, config.redstoneSparks());
        ClientMicroEffect[] modules = {sparks};
        engine.tick(FxEngine.Detail.ALL, 10, modules);
        sparks.toggle(5, 0, 0, 0);
        engine.tick(FxEngine.Detail.ALL, 30, modules);
        sparks.toggle(5, 0, 0, 0);
        assertEquals(0, engine.pool.size(), "too slow");
        engine.tick(FxEngine.Detail.ALL, 34, modules);
        sparks.toggle(5, 0, 0, 0);
        assertEquals(6, engine.pool.size());
    }

    /** A 3x3 pool of water at y 0 with stone all around. */
    private static final WaterView POND = new WaterView() {
        private boolean water(int x, int y, int z) {
            return y == 0 && Math.abs(x) <= 1 && Math.abs(z) <= 1;
        }
        public boolean sectionMayHaveWater(int x, int y, int z) { return y >> 4 == 0; }
        public boolean isSurfaceWater(int x, int y, int z) { return water(x, y, z); }
        public boolean isSolid(int x, int y, int z) { return y == 0 && !water(x, y, z); }
        public double surfaceHeight(int x, int y, int z) { return 0.875; }
    };

    @Test
    void foamFindsEverySeamAndShedsFlecks() {
        StubConfig config = new StubConfig();
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        FoamEffect foam = new FoamEffect(engine, config.waterFoam(), config.waterfallMist(), POND);
        ClientMicroEffect[] modules = {foam};
        for (int t = 1; t <= 10; t++) {
            engine.tick(FxEngine.Detail.ALL, t, modules);
        }
        assertEquals(12, foam.seams());
        for (int t = 11; t <= 60; t++) {
            engine.tick(FxEngine.Detail.ALL, t, modules);
            assertTrue(engine.pool.size() <= 800);
        }
        assertTrue(engine.pool.size() > 0);
    }

    @Test
    void aFullSeamListKeepsTheNearest() {
        StubConfig config = new StubConfig();
        config.interval = 1;
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        FoamEffect foam = new FoamEffect(engine, config.waterFoam(), config.waterfallMist(), POND, 5);
        engine.tick(FxEngine.Detail.ALL, 1, new ClientMicroEffect[] {foam});
        assertEquals(5, foam.seams());
        for (int i = 0; i < 4; i++) {
            assertEquals(1, foam.seamDistanceSquared(i), "the four nearest columns hold one seam each");
        }
        assertEquals(2, foam.seamDistanceSquared(4), "then the nearest corner");
    }

    @Test
    void offScreenDustCostsNothingAndSwitchingOffResetsOnce() {
        FxEngine engine = new FxEngine(new StubConfig(), (x, y, z, r) -> false);
        DustEffect dust = new DustEffect(engine, new StubConfig().groundDust());
        int[] resets = new int[1];
        ClientMicroEffect[] modules = {new ClientMicroEffect() {
            public String id() { return "count"; }
            public void reset() { resets[0]++; }
        }};
        engine.tick(FxEngine.Detail.ALL, 1, modules);
        dust.observe(1, 1, 0, 0, 0, 0.25, 0, 0, true, false, () -> -1);
        dust.observe(1, 2, 0, 0, 0, 0, 0, 0, true, false, () -> -1);
        assertEquals(32, engine.remaining());
        engine.tick(FxEngine.Detail.MINIMAL, 3, modules);
        engine.tick(FxEngine.Detail.MINIMAL, 4, modules);
        assertEquals(1, resets[0]);
    }

    @Test
    void caveDustStaysOutOfTheOpen() {
        StubConfig config = new StubConfig();
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        boolean[] cave = new boolean[1];
        ClientMicroEffect[] modules = {new CaveDustEffect(engine, config.caveDust(), (x, y, z) -> cave[0])};
        engine.tick(FxEngine.Detail.ALL, 1, modules);
        assertEquals(0, engine.pool.size());
        cave[0] = true;
        engine.tick(FxEngine.Detail.ALL, 2, modules);
        assertTrue(engine.pool.size() > 0);
    }

    @Test
    void eachEffectKeepsToItsCountAndSizes() {
        StubConfig config = new StubConfig();
        config.count = 5;
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        engine.tick(FxEngine.Detail.ALL, 1, new ClientMicroEffect[0]);
        for (int i = 0; i < 20; i++) {
            engine.spawn(config.groundDust(), Priority.DUST, Kind.DUST, 0, 0, 0, 0, 0, 0, 0, 10);
        }
        assertEquals(5, engine.pool.live(Kind.DUST));
        float size = engine.pool.size[engine.pool.first(Priority.DUST)];
        assertTrue(size >= 0.5f && size <= 1.2f);
        assertEquals(27, engine.remaining(), "a refused particle costs no budget");
    }

    @Test
    void debrisTurnsAwayAndKeepsItsSpeed() {
        double[] v = {-0.3, 0, 0};
        DebrisBias.apply(v, 1, 0, 0, -1, 0, 0, 1);
        assertEquals(0.3, v[0], 1.0e-9);
        double[] unchanged = {-0.3, 0.1, 0};
        DebrisBias.apply(unchanged, 1, 0, 0, -1, 0, 0, 0);
        assertEquals(-0.3, unchanged[0]);
    }

    @Test
    void theHotPathDoesNotAllocate() {
        StubConfig config = new StubConfig();
        config.live = 64;
        FxEngine engine = new FxEngine(config, (x, y, z, r) -> true);
        DustEffect dust = new DustEffect(engine, config.groundDust());
        SparkEffect sparks = new SparkEffect(engine, config.redstoneSparks());
        FoamEffect foam = new FoamEffect(engine, config.waterFoam(), config.waterfallMist(), POND);
        ClientMicroEffect[] modules = {dust, sparks, foam};
        run(engine, dust, sparks, modules, 1, 2000);
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long thread = Thread.currentThread().threadId();
        long before = bean.getThreadAllocatedBytes(thread);
        run(engine, dust, sparks, modules, 2001, 4000);
        long used = bean.getThreadAllocatedBytes(thread) - before;
        assertTrue(used < 4096, used + " bytes in 2000 full ticks");
    }

    private static void run(FxEngine engine, DustEffect dust, SparkEffect sparks, ClientMicroEffect[] modules, int from, int to) {
        for (int t = from; t <= to; t++) {
            engine.tick(FxEngine.Detail.ALL, t, modules);
            for (int e = 0; e < 40; e++) {
                dust.observe(e, t, 0, 0, 0, (t & 7) < 4 ? 0.25 : 0, 0, 0, true, true, () -> -1);
                sparks.toggle(e, 0, 0, 0);
            }
        }
    }
}
