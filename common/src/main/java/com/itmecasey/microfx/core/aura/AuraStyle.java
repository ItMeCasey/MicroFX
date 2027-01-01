package com.itmecasey.microfx.core.aura;

/** What circles an item: one per rarity above common, one for enchanted books and one per themed group of items. */
public enum AuraStyle {
    // count, smallest and largest size in tenths of a pixel
    UNCOMMON(5, 3, 5), RARE(10, 3, 6), EPIC(24, 3, 6),
    BOOK(9, 8, 12),
    FIRE(14, 3, 6), SOUL_FIRE(14, 3, 6), LAVA(10, 3, 6), WATER(10, 3, 6),
    ENDER(18, 2, 5), STAR(24, 3, 5), TOTEM(18, 3, 5), REDSTONE(10, 2, 4),
    GLOW(10, 3, 5), POTION(10, 3, 6), OCEAN(16, 3, 5), SCULK(24, 3, 5),
    AMETHYST(6, 3, 6), DRAGON(14, 6, 12);

    public final int count, minTenths, maxTenths;

    AuraStyle(int count, int minTenths, int maxTenths) {
        this.count = count;
        this.minTenths = minTenths;
        this.maxTenths = maxTenths;
    }

    /** The name used in the config file and the item tag. */
    public String key() {
        return (ordinal() < BOOK.ordinal() ? "rarity_" : "item_") + name().toLowerCase(java.util.Locale.ROOT);
    }
}
