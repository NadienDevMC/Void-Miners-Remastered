package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import nadiendev.voidminersremastered.init.CrystalSet;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Blockstates + block/item models of the mining blocks. Placeholder looks built from the EXISTING textures
 * (the laser gets its own model and the modifiers their own textures in a later phase).
 */
public class MiningModelProvider extends BlockStateProvider {
    private static final String NS = VoidMinersRemastered.MODID + ":";

    public MiningModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    protected void registerStatesAndModels() {
        // Void Resourceful Laser: miner_base with the tier's miner texture
        List<CrystalSet> sets = CrystalSet.sets();
        for (int i = 0; i < sets.size(); i++) {
            String tier = sets.get(i).name;
            DeferredHolder<Block, ? extends Block> block = MiningContent.LASERS.get(i);
            BlockModelBuilder model = models().getBuilder(block.getId().getPath())
                    .parent(new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "block/miner_base")))
                    .texture("1", NS + "block/" + tier + "/miner");
            simpleBlockWithItem(block.get(), model);
        }

        // Kind modifiers: layered like the other modifiers, with existing _core textures
        modifier(MinerKind.RESOURCE, "item", "aurantium");
        modifier(MinerKind.BOTANIC, "energy", "verdium");
        modifier(MinerKind.MOB, "speed", "rubetine");
    }

    private void modifier(MinerKind kind, String icon, String coreTier) {
        DeferredHolder<Block, ? extends Block> block = MiningContent.KIND_MODIFIERS.get(kind);
        BlockModelBuilder model = models().getBuilder(block.getId().getPath())
                .parent(new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "block/_template/quad_layer")))
                .texture("layer0", NS + "block/_core/" + icon)
                .texture("layer1", NS + "block/_core/modifier")
                .texture("layer2", NS + "block/_core/cover")
                .texture("layer3", NS + "block/" + coreTier + "/core");
        simpleBlockWithItem(block.get(), model);
    }

    @Override
    public String getName() {
        return "Void Miners mining expansion block states";
    }
}
