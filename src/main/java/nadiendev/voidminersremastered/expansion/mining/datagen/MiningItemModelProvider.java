package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Map;

/** Item models of the mining items, pointing at EXISTING textures until the texture phase. */
public class MiningItemModelProvider extends ItemModelProvider {
    private static final Map<String, String> RESONATOR_TEXTURES = Map.of(
            "diamond_resonator", "azurine",
            "emerald_resonator", "verdium",
            "debris_resonator", "aurantium",
            "umbraline_resonator", "amethystine",
            "star_resonator", "ultimate_stellar_core"
    );

    public MiningItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    protected void registerModels() {
        item(MiningContent.UMBRALINE_SHARD, "amethystine");
        item(MiningContent.YIELD_ORACLE, "yield_oracle");

        MiningContent.RESONATORS.forEach((id, item) -> item(item, RESONATOR_TEXTURES.getOrDefault(id, "amethystine")));
    }

    private void item(DeferredItem<? extends Item> item, String texture) {
        withExistingParent(item.getId().getPath(), ResourceLocation.parse("item/generated"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/" + texture));
    }

    @Override
    public String getName() {
        return "Void Miners mining expansion item models";
    }
}
