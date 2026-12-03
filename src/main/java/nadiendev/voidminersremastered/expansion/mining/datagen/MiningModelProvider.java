package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import nadiendev.voidminersremastered.init.CrystalSet;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Block states, block models and item models of every block and item of the mining module (the core model
 * providers skip them, see {@link MiningContent#ownsBlock}). Looks are built from the EXISTING textures:
 * the laser is the Void Miner model of its tier, the kind modifiers are layered like the other modifiers.
 */
public class MiningModelProvider extends ModelProvider {
    /** The miner_base model has its controller texture in slot "1". */
    private static final TextureSlot MINER_SLOT = TextureSlot.create("1");
    private static final TextureSlot LAYER3 = TextureSlot.create("layer3");

    private static final ModelTemplate MINER_BASE = new ModelTemplate(Optional.of(modLoc("block/miner_base")), Optional.empty(), MINER_SLOT);
    private static final ModelTemplate QUAD_LAYER = new ModelTemplate(Optional.of(modLoc("block/_template/quad_layer")), Optional.empty(),
            TextureSlot.LAYER0, TextureSlot.LAYER1, TextureSlot.LAYER2, LAYER3);

    private static final Map<String, String> RESONATOR_TEXTURES = Map.of(
            "diamond_resonator", "azurine",
            "emerald_resonator", "verdium",
            "debris_resonator", "aurantium",
            "umbraline_resonator", "amethystine",
            "star_resonator", "ultimate_stellar_core"
    );

    public MiningModelProvider(PackOutput output) {
        super(output, VoidMinersRemastered.MODID);
    }

    @Override
    public String getName() {
        return "Void Miners mining expansion model definitions";
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return BuiltInRegistries.BLOCK.listElements()
                .filter(holder -> holder.getKey().identifier().getNamespace().equals(this.modId))
                .filter(MiningContent::ownsBlock);
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return BuiltInRegistries.ITEM.listElements()
                .filter(holder -> holder.getKey().identifier().getNamespace().equals(this.modId))
                .filter(MiningContent::ownsItem);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // Void Resourceful Laser: miner_base with the tier's miner texture
        List<CrystalSet> sets = CrystalSet.sets();
        for (int i = 0; i < sets.size(); i++) {
            String tier = sets.get(i).name;
            Block block = MiningContent.LASERS.get(i).get();
            TextureMapping mapping = new TextureMapping();
            mapping.put(MINER_SLOT, texture("block/" + tier + "/miner"));
            Identifier model = MINER_BASE.create(block, mapping, blockModels.modelOutput);
            simpleBlockWithItem(blockModels, block, model);
        }

        // Kind modifiers: layered like the other modifiers, with existing _core textures
        modifier(blockModels, MinerKind.RESOURCE, "item", "aurantium");
        modifier(blockModels, MinerKind.BOTANIC, "energy", "verdium");
        modifier(blockModels, MinerKind.MOB, "speed", "rubetine");

        // Items, pointing at EXISTING textures until the texture phase
        item(itemModels, MiningContent.UMBRALINE_SHARD, "amethystine");
        item(itemModels, MiningContent.YIELD_ORACLE, "yield_oracle");
        MiningContent.RESONATORS.forEach((id, item) -> item(itemModels, item, RESONATOR_TEXTURES.getOrDefault(id, "amethystine")));
    }

    // ------------------------------------------------------------------------------------------

    private static Identifier modLoc(String path) {
        return Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path);
    }

    private static Material texture(String path) {
        return new Material(modLoc(path));
    }

    private static void simpleBlockWithItem(BlockModelGenerators blockModels, Block block, Identifier model) {
        blockModels.blockStateOutput.accept(
                BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }

    private static void modifier(BlockModelGenerators blockModels, MinerKind kind, String icon, String coreTier) {
        DeferredHolder<Block, ? extends Block> holder = MiningContent.KIND_MODIFIERS.get(kind);
        Block block = holder.get();
        TextureMapping mapping = new TextureMapping();
        mapping.put(TextureSlot.LAYER0, texture("block/_core/" + icon));
        mapping.put(TextureSlot.LAYER1, texture("block/_core/modifier"));
        mapping.put(TextureSlot.LAYER2, texture("block/_core/cover"));
        mapping.put(LAYER3, texture("block/" + coreTier + "/core"));
        Identifier model = QUAD_LAYER.create(block, mapping, blockModels.modelOutput);
        simpleBlockWithItem(blockModels, block, model);
    }

    private static void item(ItemModelGenerators itemModels, DeferredItem<? extends Item> item, String textureName) {
        Item value = item.get();
        Identifier model = ModelTemplates.FLAT_ITEM.create(
                ModelLocationUtils.getModelLocation(value), TextureMapping.layer0(texture("item/" + textureName)), itemModels.modelOutput);
        itemModels.itemModelOutput.accept(value, ItemModelUtils.plainModel(model));
    }
}
