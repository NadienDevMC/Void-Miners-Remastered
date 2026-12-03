package nadiendev.voidminersremastered.expansion.energy.registry;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.item.WirelessCardItem;
import nadiendev.voidminersremastered.init.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

public final class EnergyItems {
    private EnergyItems() {}

    public static final DeferredItem<Item> INFINITE_RANGE_CARD = ModItems.ITEMS.<Item>registerItem(WirelessCardItem.Type.INFINITE_RANGE.id,
            p -> new WirelessCardItem(p, WirelessCardItem.Type.INFINITE_RANGE), () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    public static final DeferredItem<Item> DIMENSIONAL_CARD = ModItems.ITEMS.<Item>registerItem(WirelessCardItem.Type.DIMENSIONAL.id,
            p -> new WirelessCardItem(p, WirelessCardItem.Type.DIMENSIONAL), () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static void bindFeatures() {
        FeatureConfig.bind(INFINITE_RANGE_CARD, WirelessCardItem.Type.INFINITE_RANGE.featureKey);
        FeatureConfig.bind(DIMENSIONAL_CARD, WirelessCardItem.Type.DIMENSIONAL.featureKey);
    }

    public static void init() {}
}
