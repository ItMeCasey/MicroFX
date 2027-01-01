package com.itmecasey.microfx.core.aura;

/**
 * Where each particle of an effect is at a moment. Nothing is stored: a particle's place is worked out from the time, so
 * it follows the item exactly, in the hand or in the world, and nothing is allocated.
 */
public final class Aura {
    private static final float TAU = (float) (Math.PI * 2);

    /** One particle: offset from the item in units of the effect's radius, strength, size and color. */
    public static final class Sample {
        public float x, y, z;
        /** 0 to 1. */
        public float alpha;
        /** 0 for the smallest configured size, 1 for the largest. */
        public float size;
        public int rgb;
        /** 0 to 25 for a letter of the enchanting alphabet, -1 for a plain speck. */
        public int letter;
    }

    /**
     * @param i    which particle, of {@code n}
     * @param time in ticks, already scaled by the speed setting
     * @param seed differs between holders so that two do not move in step
     * @param tint the item's own color, for potions
     */
    public static void sample(AuraStyle style, int i, int n, float time, int seed, int tint, Sample out) {
        int id = seed * 31 + i;
        float h1 = hash(id), h2 = hash(id + 101), h3 = hash(id + 211), h4 = hash(id + 307);
        float turn = (float) i / n;
        out.letter = -1;
        out.size = h4;
        out.alpha = 1;
        switch (style) {
            case UNCOMMON -> {
                float p = frac(time / 45 + turn);
                set(out, (h2 - 0.5f) * 1.8f, h3 - 0.7f + p * 0.9f, (h4 - 0.5f) * 1.8f, 0xFFF255);
                out.alpha = wave(p);
            }
            case RARE -> {
                float a = time * 0.1f + turn * TAU;
                set(out, cos(a), 0.3f * sin(a), sin(a), i % 3 == 0 ? 0xC8FFFF : 0x40F0FF);
                out.alpha = 0.75f + 0.25f * sin(time * 0.3f + i);
            }
            case EPIC -> {
                int burst = n / 4;
                if (i < burst) {
                    float p = frac(time / 50);
                    float a = (float) i / Math.max(1, burst) * TAU;
                    float out1 = 0.3f + p * 6;
                    set(out, cos(a) * out1, sin(a) * out1, 0, 0xFFFFFF);
                    out.alpha = p < 0.25f ? 1 - p * 4 : 0;
                } else {
                    int strand = i & 1;
                    float p = frac(time / 55 + (float) (i / 2) / Math.max(1, (n - burst) / 2));
                    float a = p * TAU * 2 + strand * (TAU / 2) + time * 0.05f;
                    set(out, cos(a), (p - 0.5f) * 2.2f, sin(a), strand == 0 ? 0xFF55FF : 0xA050FF);
                    out.alpha = wave(p) * 0.6f + 0.4f;
                }
            }
            case BOOK -> {
                float a = time * 0.035f + turn * TAU;
                float wide = 1.1f + h2 * 0.5f;
                set(out, cos(a) * wide, sin(time * 0.06f + h1 * TAU) * 0.7f, sin(a) * wide, h3 < 0.5f ? 0xE0C8FF : 0xA890FF);
                float p = frac(time / 40 + h1);
                out.alpha = wave(p);
                out.letter = (int) (hash(id * 17 + (int) Math.floor(time / 40 + h1)) * 26) % 26;
            }
            case FIRE, SOUL_FIRE -> {
                boolean smoke = i % 4 == 3;
                float p = frac(time / (smoke ? 44 : 22) + h1);
                float sway = sin(p * 6 + h3 * TAU) * 0.2f;
                int hot = style == AuraStyle.FIRE ? 0xFFD040 : 0x80F8FF;
                int cool = style == AuraStyle.FIRE ? 0xFF4010 : 0x2080D0;
                set(out, (h2 - 0.5f) * 0.9f + sway, p * (smoke ? 2.6f : 1.8f), (h4 - 0.5f) * 0.9f,
                        smoke ? 0x707070 : p < 0.45f ? hot : cool);
                out.alpha = (1 - p) * (smoke ? 0.55f : 1);
                out.size = smoke ? 0.6f + p * 0.4f : h4 * (1 - p);
            }
            case LAVA -> {
                float p = frac(time / 28 + h1);
                if (i % 2 == 0) {
                    set(out, (h2 - 0.5f), 0.8f - p * p * 2.4f, (h3 - 0.5f), 0xFF7A10);
                } else {
                    float a = h2 * TAU;
                    set(out, cos(a) * p * 1.6f, p * 2.2f - p * p * 2.8f, sin(a) * p * 1.6f, 0xFFC830);
                }
                out.alpha = 1 - p * p;
            }
            case WATER -> {
                float p = frac(time / 36 + turn);
                // From the rim downward.
                set(out, (h2 - 0.5f) * 0.8f, 0.8f - p * p * 2.4f, (h3 - 0.5f) * 0.8f, 0x4C8CFF);
                out.alpha = p < 0.8f ? 1 : (1 - p) * 5;
            }
            case ENDER -> {
                float p = frac(time / 30 + h1);
                float a = h2 * TAU, up = h3 * 2 - 1, flat = (float) Math.sqrt(1 - up * up);
                float far = 2 * (1 - p);
                set(out, cos(a) * flat * far, up * far, sin(a) * flat * far, h4 < 0.5f ? 0xC040F0 : 0x7020A0);
                out.alpha = p;
            }
            case STAR -> {
                int rays = 6;
                float along = frac(turn * rays) * 1.6f + 0.4f;
                float a = (float) (i * rays / n) / rays * TAU + time * 0.02f;
                float pulse = 0.8f + 0.2f * sin(time * 0.15f + (i * rays / n));
                set(out, cos(a) * along * pulse, sin(a) * along * pulse, 0, h4 < 0.7f ? 0xFFFFF0 : 0xB8E8FF);
                out.alpha = (1 - along / 2.2f) * (0.6f + 0.4f * sin(time * 0.4f + i));
            }
            case TOTEM -> {
                float p = frac(time / 40 + turn);
                float a = p * TAU * 2 + (i & 1) * (TAU / 2);
                set(out, cos(a), p * 2.6f - 1.1f, sin(a), (i & 1) == 0 ? 0x60FF60 : 0xFFD83D);
                out.alpha = wave(p);
            }
            case REDSTONE -> {
                float p = frac(time / 14 + h1);
                set(out, (h2 - 0.5f) * 1.6f + (h4 - 0.5f) * p, (h3 - 0.5f) + p * 1.2f - p * p * 1.4f,
                        (h1 - 0.5f) * 1.2f, p < 0.4f ? 0xFF7A30 : 0xFF1A10);
                out.alpha = 1 - p;
            }
            case GLOW -> {
                set(out, (h2 - 0.5f) * 2.4f + sin(time * 0.03f + h1 * TAU) * 0.3f,
                        (h3 - 0.5f) * 2 + sin(time * 0.045f + h4 * TAU) * 0.3f,
                        (h4 - 0.5f) * 2.4f + cos(time * 0.035f + h2 * TAU) * 0.3f, 0xE0FF70);
                out.alpha = 0.55f + 0.45f * sin(time * 0.1f + h1 * TAU);
            }
            case POTION -> {
                float p = frac(time / 32 + h1);
                set(out, (h2 - 0.5f) * 1.2f + sin(time * 0.15f + h3 * TAU) * 0.12f, p * 2.2f - 0.6f,
                        (h3 - 0.5f) * 1.2f, tint);
                out.alpha = p < 0.85f ? 0.9f : (1 - p) * 6;
            }
            case OCEAN -> {
                float a = time * 0.09f + turn * TAU;
                float wide = 0.8f + h2 * 0.5f;
                set(out, cos(a) * wide, sin(a * 2 + h1 * TAU) * 0.6f, sin(a) * wide, h3 < 0.6f ? 0x40E0D0 : 0xD0F8FF);
                out.alpha = 0.85f;
            }
            case SCULK -> {
                float p = frac(time / 45 + (i & 1) * 0.5f);
                float a = turn * TAU;
                float far = 0.3f + p * 1.9f;
                set(out, cos(a) * far, sin(a) * far, 0, (i & 2) == 0 ? 0x18C8C8 : 0x0A6070);
                out.alpha = (1 - p);
            }
            case AMETHYST -> {
                float cycle = time / 22 + h1;
                int spot = id * 13 + (int) Math.floor(cycle);
                set(out, (hash(spot) - 0.5f) * 2, (hash(spot + 7) - 0.5f) * 2, (hash(spot + 19) - 0.5f) * 2, 0xD0A8FF);
                float w = wave(frac(cycle));
                out.alpha = w * w * w;
                out.size = w;
            }
            case DRAGON -> {
                float a = time * 0.025f * (h2 < 0.5f ? 1 : -1) + turn * TAU;
                float wide = 0.6f + h3;
                set(out, cos(a) * wide, (h1 - 0.5f) * 1.8f + sin(time * 0.05f + h4 * TAU) * 0.35f, sin(a) * wide,
                        h4 < 0.5f ? 0x9020D0 : 0xE060E0);
                out.alpha = 0.3f + 0.25f * sin(time * 0.07f + h1 * TAU);
            }
        }
    }

    private static void set(Sample out, float x, float y, float z, int rgb) {
        out.x = x;
        out.y = y;
        out.z = z;
        out.rgb = rgb;
    }

    private static float hash(int n) {
        n = (n ^ 61) ^ (n >>> 16);
        n *= 9;
        n ^= n >>> 4;
        n *= 0x27d4eb2d;
        n ^= n >>> 15;
        return (n >>> 8) * 0x1.0p-24f;
    }

    private static float frac(float value) {
        return value - (float) Math.floor(value);
    }

    /** 0 at both ends of a life, 1 in the middle. */
    private static float wave(float p) {
        return sin(p * TAU / 2);
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private Aura() {
    }
}
