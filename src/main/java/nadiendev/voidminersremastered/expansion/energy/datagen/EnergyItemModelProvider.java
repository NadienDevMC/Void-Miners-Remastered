package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item models of the wireless cards (placeholder textures until the texture phase). */
public class EnergyItemModelProvider extends ItemModelProvider {
    public EnergyItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    public String getName() {
        return "Energy Item Models: " + VoidMinersRemastered.MODID;
    }

    @Override
    protected void registerModels() {
        withExistingParent(EnergyItems.INFINITE_RANGE_CARD.getId().getPath(), ResourceLocation.parse("item/generated"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/infinite_range"));
        withExistingParent(EnergyItems.DIMENSIONAL_CARD.getId().getPath(), ResourceLocation.parse("item/generated"))
                .texture("layer0", ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/dimensional_range"));
    }
}
