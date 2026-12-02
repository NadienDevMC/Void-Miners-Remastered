package nadiendev.voidminersremastered.expansion.energy.registry;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.item.WirelessCardItem;
import nadiendev.voidminersremastered.init.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

public final class EnergyItems {
    private EnergyItems() {}

    public static final DeferredItem<Item> INFINITE_RANGE_CARD = ModItems.ITEMS.register(WirelessCardItem.Type.INFINITE_RANGE.id,
            () -> new WirelessCardItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), WirelessCardItem.Type.INFINITE_RANGE));

    public static final DeferredItem<Item> DIMENSIONAL_CARD = ModItems.ITEMS.register(WirelessCardItem.Type.DIMENSIONAL.id,
            () -> new WirelessCardItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE), WirelessCardItem.Type.DIMENSIONAL));

    public static void bindFeatures() {
        FeatureConfig.bind(INFINITE_RANGE_CARD, WirelessCardItem.Type.INFINITE_RANGE.featureKey);
        FeatureConfig.bind(DIMENSIONAL_CARD, WirelessCardItem.Type.DIMENSIONAL.featureKey);
    }

    public static void init() {}
}
