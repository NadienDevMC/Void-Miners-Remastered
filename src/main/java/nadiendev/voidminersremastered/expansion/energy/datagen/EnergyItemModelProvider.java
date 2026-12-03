package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.stream.Stream;

/** Item models of the wireless cards (existing textures item/infinite_range and item/dimensional_range). */
public class EnergyItemModelProvider extends ModelProvider {
    public EnergyItemModelProvider(PackOutput output) {
        super(output, VoidMinersRemastered.MODID);
    }

    @Override
    public String getName() {
        return "Energy Item Model Definitions - " + this.modId;
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return Stream.of(EnergyItems.INFINITE_RANGE_CARD, EnergyItems.DIMENSIONAL_CARD);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        flat(itemModels, EnergyItems.INFINITE_RANGE_CARD, "infinite_range");
        flat(itemModels, EnergyItems.DIMENSIONAL_CARD, "dimensional_range");
    }

    private static void flat(ItemModelGenerators itemModels, DeferredHolder<Item, ? extends Item> holder, String textureName) {
        Item item = holder.get();
        Material texture = new Material(Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/" + textureName));
        Identifier model = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(item), TextureMapping.layer0(texture), itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }
}
