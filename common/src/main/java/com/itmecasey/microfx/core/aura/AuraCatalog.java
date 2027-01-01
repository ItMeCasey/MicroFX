package com.itmecasey.microfx.core.aura;

import java.util.HashMap;
import java.util.Map;

/** Which vanilla items have an effect of their own. Item tags add to this where a world provides them. */
public final class AuraCatalog {
    private static final Map<String, AuraStyle> ITEMS = new HashMap<>();

    static {
        put(AuraStyle.BOOK, "enchanted_book");
        put(AuraStyle.FIRE, "torch", "lantern", "campfire", "jack_o_lantern", "copper_torch");
        put(AuraStyle.SOUL_FIRE, "soul_torch", "soul_lantern", "soul_campfire");
        put(AuraStyle.LAVA, "lava_bucket", "blaze_rod", "blaze_powder", "fire_charge", "magma_cream", "magma_block");
        put(AuraStyle.WATER, "water_bucket", "cod_bucket", "salmon_bucket", "pufferfish_bucket", "tropical_fish_bucket",
                "axolotl_bucket", "tadpole_bucket", "wet_sponge");
        put(AuraStyle.ENDER, "ender_pearl", "ender_eye", "chorus_fruit", "popped_chorus_fruit", "ender_chest");
        put(AuraStyle.STAR, "nether_star", "beacon");
        put(AuraStyle.TOTEM, "totem_of_undying");
        put(AuraStyle.REDSTONE, "redstone", "redstone_torch", "redstone_block");
        put(AuraStyle.GLOW, "glowstone_dust", "glowstone", "glow_berries", "glow_ink_sac");
        put(AuraStyle.POTION, "potion", "splash_potion", "lingering_potion");
        put(AuraStyle.OCEAN, "heart_of_the_sea", "trident", "conduit", "nautilus_shell");
        put(AuraStyle.SCULK, "echo_shard", "sculk", "sculk_catalyst", "sculk_sensor", "calibrated_sculk_sensor",
                "sculk_shrieker", "sculk_vein", "recovery_compass");
        put(AuraStyle.AMETHYST, "amethyst_shard", "amethyst_block", "amethyst_cluster");
        put(AuraStyle.DRAGON, "dragon_egg", "dragon_breath", "dragon_head", "elytra");
    }

    private static void put(AuraStyle style, String... names) {
        for (String name : names) {
            ITEMS.put(name, style);
        }
    }

    /** The item's own effect, or null. */
    public static AuraStyle of(String namespace, String path) {
        return namespace.equals("minecraft") ? ITEMS.get(path) : null;
    }

    /** Held at an angle and much longer than wide, so particles have to run along it. */
    public static boolean isLong(String path) {
        return path.endsWith("_sword") || path.endsWith("_axe") || path.endsWith("_pickaxe") || path.endsWith("_shovel")
                || path.endsWith("_hoe") || path.equals("mace") || path.equals("stick") || path.equals("bone")
                || path.equals("blaze_rod") || path.equals("breeze_rod") || path.equals("end_rod");
    }

    private AuraCatalog() {
    }
}
