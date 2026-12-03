package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.stream.Stream;

/**
 * Placeholder item models (vanilla netherite textures for the gear, storage upgrade textures for the modules).
 * 26.1.2: ModelProvider + ItemModelGenerators (each item also gets its client item definition).
 * Owns only the plain nanobot items; the nanobot block items belong to {@link NanobotBlockStateProvider}.
 */
public class NanobotItemModelProvider extends ModelProvider {
    public NanobotItemModelProvider(PackOutput output) {
        super(output, VoidMinersRemastered.MODID);
    }

    @Override
    public String getName() {
        return "Void Miners Nanobot Item Models";
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return BuiltInRegistries.ITEM.listElements()
                .filter(holder -> holder.getKey().identifier().getNamespace().equals(this.modId))
                .filter(holder -> !(holder.value() instanceof BlockItem) && NanobotContent.ownsItem(holder.value()));
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        NanobotContent.ARMOR.forEach((piece, holder) ->
                item(itemModels, holder.get(), ModelTemplates.FLAT_ITEM, new Material(Identifier.withDefaultNamespace("item/netherite_" + piece))));
        item(itemModels, NanobotContent.EXCAVATOR.get(), ModelTemplates.FLAT_HANDHELD_ITEM,
                new Material(Identifier.withDefaultNamespace("item/netherite_pickaxe")));
        item(itemModels, NanobotContent.CAPACITY_MODULE.get(), ModelTemplates.FLAT_ITEM,
                new Material(Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/storage_upgrade_mk2")));
        item(itemModels, NanobotContent.AREA_MODULE.get(), ModelTemplates.FLAT_ITEM,
                new Material(Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/storage_upgrade_mk3")));
    }

    private static void item(ItemModelGenerators itemModels, Item item, ModelTemplate template, Material texture) {
        Identifier model = template.create(ModelLocationUtils.getModelLocation(item), TextureMapping.layer0(texture), itemModels.modelOutput);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }
}
