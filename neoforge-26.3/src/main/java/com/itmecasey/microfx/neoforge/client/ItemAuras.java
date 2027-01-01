package com.itmecasey.microfx.neoforge.client;

import com.itmecasey.microfx.ModInfo;
import com.itmecasey.microfx.core.aura.AuraCatalog;
import com.itmecasey.microfx.core.aura.AuraStyle;
import com.itmecasey.microfx.script.ScriptState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;

/** Which effect an item stack gets. */
final class ItemAuras {
    private static final AuraStyle[] STYLES = AuraStyle.values();

    @SuppressWarnings("unchecked")
    private final TagKey<Item>[] tags = new TagKey[STYLES.length];
    /** Looked up once per item; empty for none. */
    private final Map<Item, Optional<AuraStyle>> known = new IdentityHashMap<>();

    private final Map<Item, String> ids = new IdentityHashMap<>();

    ItemAuras() {
        for (AuraStyle style : STYLES) {
            tags[style.ordinal()] = TagKey.create(Registries.ITEM,
                    Identifier.fromNamespaceAndPath(ModInfo.ID, "aura/" + style.key()));
        }
    }

    /** An item's own effect, else its rarity's, else null. */
    AuraStyle style(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (ScriptState.hasItemOverrides()) {
            String chosen = ScriptState.itemEffect(ids.computeIfAbsent(stack.getItem(),
                    item -> BuiltInRegistries.ITEM.getKey(item).toString()));
            if (chosen != null) {
                return ScriptState.style(chosen);
            }
        }
        for (AuraStyle style : STYLES) {
            if (stack.is(tags[style.ordinal()])) {
                return style;
            }
        }
        Optional<AuraStyle> own = known.computeIfAbsent(stack.getItem(), item -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            return Optional.ofNullable(AuraCatalog.of(id.getNamespace(), id.getPath()));
        });
        if (own.isPresent()) {
            return own.get();
        }
        Rarity rarity = stack.getRarity();
        if (rarity == Rarity.COMMON) {
            return null;
        }
        // Anything another mod adds above these gets the grandest.
        return rarity == Rarity.UNCOMMON ? AuraStyle.UNCOMMON : rarity == Rarity.RARE ? AuraStyle.RARE : AuraStyle.EPIC;
    }

    /** The style an item id shows without any script, or null. */
    String styleName(String id) {
        Identifier key = Identifier.tryParse(id);
        if (key == null || Minecraft.getInstance().level == null || !BuiltInRegistries.ITEM.containsKey(key)) {
            return null;
        }
        AuraStyle style = style(new ItemStack(BuiltInRegistries.ITEM.getValue(key)));
        return style == null ? null : style.key();
    }

    static boolean isLong(ItemStack stack) {
        return AuraCatalog.isLong(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
    }

    static int tint(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return potion == null ? 0x80C0FF : potion.getColor() & 0xFFFFFF;
    }
}
