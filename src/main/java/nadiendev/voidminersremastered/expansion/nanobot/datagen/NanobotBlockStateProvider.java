package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Placeholder models for the nanobot blocks. They only point at textures that already exist
 * (final textures are a later phase). Models go to {@code models/block/nanobot/}.
 */
public class NanobotBlockStateProvider extends BlockStateProvider {
    private static final String NS = VoidMinersRemastered.MODID + ":block/";

    public NanobotBlockStateProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    public String getName() {
        return "Void Miners Nanobot Block States";
    }

    @Override
    protected void registerStatesAndModels() {
        for (String tier : VoidMinersRemastered.TIERS) {
            DeferredHolder<Block, ?> spire = NanobotContent.SPIRES.get(tier);
            BlockModelBuilder spireModel = models().getBuilder("nanobot/" + spire.getId().getPath())
                    .parent(unchecked(NS + "solar_panel_base"))
                    .texture("1", NS + tier + "/miner");
            horizontalBlock(spire.get(), spireModel);
            simpleBlockItem(spire.get(), spireModel);

            DeferredHolder<Block, ?> tether = NanobotContent.TETHERS.get(tier);
            BlockModelBuilder tetherModel = models().getBuilder("nanobot/" + tether.getId().getPath())
                    .parent(unchecked(NS + "miner_base"))
                    .texture("1", NS + tier + "/miner");
            horizontalBlock(tether.get(), tetherModel);
            simpleBlockItem(tether.get(), tetherModel);
        }

        NanobotEffect[] effects = NanobotEffect.values();
        String[] icons = {"speed", "energy", "item"};
        for (int i = 0; i < effects.length; i++) {
            NanobotEffect effect = effects[i];
            String coreTier = VoidMinersRemastered.TIERS.get(i % VoidMinersRemastered.TIERS.size());
            String icon = effect.isSpecial() ? "item" : icons[i % icons.length];
            DeferredHolder<Block, ?> holder = NanobotContent.MODIFIERS.get(effect);
            BlockModelBuilder model = models().getBuilder("nanobot/" + holder.getId().getPath())
                    .parent(unchecked(NS + "_template/quad_layer"))
                    .texture("layer0", NS + "_core/" + icon)
                    .texture("layer1", NS + "_core/modifier")
                    .texture("layer2", NS + "_core/cover")
                    .texture("layer3", NS + coreTier + "/core");
            simpleBlockWithItem(holder.get(), model);
        }

    }


    private static ModelFile unchecked(String location) {
        return new ModelFile.UncheckedModelFile(ResourceLocation.parse(location));
    }
}
