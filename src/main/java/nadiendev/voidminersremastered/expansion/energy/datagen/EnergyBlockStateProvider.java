package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Block states + block/item models (and the client item definitions) of the energy module blocks only.
 * Only EXISTING textures are used (placeholders until the texture phase), through the shared layered templates
 * in models/block/_template. The core providers skip these blocks through ExpansionModule#ownsModels.
 */
public class EnergyBlockStateProvider extends ModelProvider {
    private static final String NS = "block/";

    private static final TextureSlot LAYER3 = TextureSlot.create("layer3");
    private static final TextureSlot SLOT_1 = TextureSlot.create("1");

    private static final ModelTemplate TRIPLE_LAYER = new ModelTemplate(Optional.of(modLoc("block/_template/triple_layer")), Optional.empty(),
            TextureSlot.LAYER0, TextureSlot.LAYER1, TextureSlot.LAYER2);
    private static final ModelTemplate QUAD_LAYER = new ModelTemplate(Optional.of(modLoc("block/_template/quad_layer")), Optional.empty(),
            TextureSlot.LAYER0, TextureSlot.LAYER1, TextureSlot.LAYER2, LAYER3);
    /** The controller model (miner_base_full) takes the tier texture in slot "1". */
    private static final ModelTemplate MACHINE = new ModelTemplate(Optional.of(modLoc("block/miner_base_full")), Optional.empty(), SLOT_1);

    public EnergyBlockStateProvider(PackOutput output) {
        super(output, VoidMinersRemastered.MODID);
    }

    @Override
    public String getName() {
        return "Energy Block Model Definitions - " + this.modId;
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return EnergyBlocks.all().stream();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        Set<Identifier> ids = EnergyBlocks.all().stream().map(DeferredHolder::getId).collect(Collectors.toSet());
        return BuiltInRegistries.ITEM.listElements()
                .filter(holder -> holder.value() instanceof BlockItem)
                .filter(holder -> ids.contains(holder.getKey().identifier()));
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        EnergyBlocks.CONTROLLERS.forEach((kind, byTier) -> byTier.forEach((tier, holder) ->
                machine(blockModels, holder, tier)));

        EnergyBlocks.RAINFALL_CONDENSERS.forEach((tier, holder) ->
                quad(blockModels, holder, NS + "_core/speed", NS + "_core/modifier", NS + "_core/cover", NS + tier + "/core"));
        EnergyBlocks.ION_SIPHONS.forEach((tier, holder) ->
                quad(blockModels, holder, NS + "_core/energy", NS + "_core/modifier", NS + "_core/cover", NS + tier + "/core"));

        EnergyBlocks.COOLANT_VENTS.forEach((grade, holder) ->
                quad(blockModels, holder, NS + "null/modifier", NS + "_core/modifier", NS + "_core/cover", NS + coolantCore(grade) + "/core"));

        triple(blockModels, EnergyBlocks.STORM_CONDUIT, NS + "null/frame", NS + "_core/frame", NS + "_core/cover");
        quad(blockModels, EnergyBlocks.STORM_SPIRE, NS + "null/modifier", NS + "_core/energy", NS + "_core/cover", NS + "citrinetine/core");
        quad(blockModels, EnergyBlocks.VOID_CELL, NS + "null/frame", NS + "_core/modifier", NS + "_core/cover", NS + "caerium/core");
    }

    private static String coolantCore(CoolingBlock.Grade grade) {
        return switch (grade) {
            case HYDRO -> "caerium";
            case FROST -> "azurine";
            case CRYO -> "verdium";
            case STASIS -> "amethystine";
        };
    }

    private static Identifier modLoc(String path) {
        return Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path);
    }

    private static Material texture(String path) {
        return new Material(modLoc(path));
    }

    private static void machine(BlockModelGenerators blockModels, DeferredHolder<Block, ? extends Block> holder, String tier) {
        Block block = holder.get();
        TextureMapping mapping = new TextureMapping().put(SLOT_1, texture(NS + tier + "/miner"));
        Identifier model = MACHINE.create(block, mapping, blockModels.modelOutput);
        // controllers have a horizontal FACING (outward direction); the model has no distinct front yet
        blockModels.blockStateOutput.accept(MultiVariantGenerator
                .dispatch(block, BlockModelGenerators.plainVariant(model))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(block, model);
    }

    private static void triple(BlockModelGenerators blockModels, DeferredHolder<Block, ? extends Block> holder, String layer0, String layer1, String layer2) {
        Block block = holder.get();
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.LAYER0, texture(layer0))
                .put(TextureSlot.LAYER1, texture(layer1))
                .put(TextureSlot.LAYER2, texture(layer2));
        simple(blockModels, block, TRIPLE_LAYER.create(block, mapping, blockModels.modelOutput));
    }

    private static void quad(BlockModelGenerators blockModels, DeferredHolder<Block, ? extends Block> holder, String layer0, String layer1, String layer2, String layer3) {
        Block block = holder.get();
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.LAYER0, texture(layer0))
                .put(TextureSlot.LAYER1, texture(layer1))
                .put(TextureSlot.LAYER2, texture(layer2))
                .put(LAYER3, texture(layer3));
        simple(blockModels, block, QUAD_LAYER.create(block, mapping, blockModels.modelOutput));
    }

    /** One variant + the block item pointing at the same model. */
    private static void simple(BlockModelGenerators blockModels, Block block, Identifier model) {
        blockModels.blockStateOutput.accept(
                BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }
}
