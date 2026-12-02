package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Block states + block/item models of the energy module. Only EXISTING textures are used (placeholders until
 * the texture phase), through the shared layered templates in models/block/_template.
 */
public class EnergyBlockStateProvider extends BlockStateProvider {
    private static final String NS = VoidMinersRemastered.MODID + ":block/";

    public EnergyBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    public String getName() {
        return "Energy Block States: " + VoidMinersRemastered.MODID;
    }

    @Override
    protected void registerStatesAndModels() {
        EnergyBlocks.CONTROLLERS.forEach((kind, byTier) -> byTier.forEach((tier, holder) ->
                machine(holder, "miner_base_full", tier)));

        EnergyBlocks.RAINFALL_CONDENSERS.forEach((tier, holder) ->
                quad(holder, NS + "_core/speed", NS + "_core/modifier", NS + "_core/cover", NS + tier + "/core"));
        EnergyBlocks.ION_SIPHONS.forEach((tier, holder) ->
                quad(holder, NS + "_core/energy", NS + "_core/modifier", NS + "_core/cover", NS + tier + "/core"));

        EnergyBlocks.COOLANT_VENTS.forEach((grade, holder) ->
                quad(holder, NS + "null/modifier", NS + "_core/modifier", NS + "_core/cover", NS + coolantCore(grade) + "/core"));

        triple(EnergyBlocks.STORM_CONDUIT, NS + "null/frame", NS + "_core/frame", NS + "_core/cover");
        quad(EnergyBlocks.STORM_SPIRE, NS + "null/modifier", NS + "_core/energy", NS + "_core/cover", NS + "citrinetine/core");
        quad(EnergyBlocks.VOID_CELL, NS + "null/frame", NS + "_core/modifier", NS + "_core/cover", NS + "caerium/core");
    }

    private static String coolantCore(CoolingBlock.Grade grade) {
        return switch (grade) {
            case HYDRO -> "caerium";
            case FROST -> "azurine";
            case CRYO -> "verdium";
            case STASIS -> "amethystine";
        };
    }

    private void machine(DeferredHolder<Block, ? extends Block> block, String base, String tier) {
        BlockModelBuilder model = models().getBuilder(block.getId().getPath())
                .parent(new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "block/" + base)))
                .texture("1", NS + tier + "/miner");
        // controllers have a horizontal FACING (outward direction); the model has no distinct front yet
        horizontalBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    private ModelFile.UncheckedModelFile template(String name) {
        return new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "block/_template/" + name));
    }

    private void triple(DeferredHolder<Block, ? extends Block> block, String layer0, String layer1, String layer2) {
        BlockModelBuilder model = models().getBuilder(block.getId().getPath())
                .parent(template("triple_layer"))
                .texture("layer0", layer0)
                .texture("layer1", layer1)
                .texture("layer2", layer2);
        simpleBlockWithItem(block.get(), model);
    }

    private void quad(DeferredHolder<Block, ? extends Block> block, String layer0, String layer1, String layer2, String layer3) {
        BlockModelBuilder model = models().getBuilder(block.getId().getPath())
                .parent(template("quad_layer"))
                .texture("layer0", layer0)
                .texture("layer1", layer1)
                .texture("layer2", layer2)
                .texture("layer3", layer3);
        simpleBlockWithItem(block.get(), model);
    }
}
