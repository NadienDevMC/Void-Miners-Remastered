package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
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
import java.util.stream.Stream;

/**
 * Placeholder models for the nanobot blocks (they only point at textures that already exist; final textures are a
 * later phase) plus the blockstates and block item models. Models go to {@code models/block/nanobot/}.
 * 26.1.2: ModelProvider + BlockModelGenerators replace BlockStateProvider. Owns only the nanobot blocks and their block items.
 */
public class NanobotBlockStateProvider extends ModelProvider {
    private static final TextureSlot SLOT_1 = TextureSlot.create("1");
    private static final TextureSlot LAYER3 = TextureSlot.create("layer3");

    /** Same parents as 1.21.1: the solar controller model for the Spire, the miner controller model for the Tether. */
    private static final ModelTemplate SPIRE_TEMPLATE = new ModelTemplate(Optional.of(modLoc("block/solar_panel_base")), Optional.empty(), SLOT_1);
    private static final ModelTemplate TETHER_TEMPLATE = new ModelTemplate(Optional.of(modLoc("block/miner_base")), Optional.empty(), SLOT_1);
    private static final ModelTemplate QUAD_LAYER = new ModelTemplate(Optional.of(modLoc("block/_template/quad_layer")), Optional.empty(),
            TextureSlot.LAYER0, TextureSlot.LAYER1, TextureSlot.LAYER2, LAYER3);

    public NanobotBlockStateProvider(PackOutput output) {
        super(output, VoidMinersRemastered.MODID);
    }

    @Override
    public String getName() {
        return "Void Miners Nanobot Block States";
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return BuiltInRegistries.BLOCK.listElements()
                .filter(holder -> holder.getKey().identifier().getNamespace().equals(this.modId))
                .filter(holder -> NanobotContent.ownsBlock(holder.value()));
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return BuiltInRegistries.ITEM.listElements()
                .filter(holder -> holder.getKey().identifier().getNamespace().equals(this.modId))
                .filter(holder -> holder.value() instanceof BlockItem && NanobotContent.ownsItem(holder.value()));
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        for (String tier : VoidMinersRemastered.TIERS) {
            facingBlock(blockModels, NanobotContent.SPIRES.get(tier), SPIRE_TEMPLATE, tier);
            facingBlock(blockModels, NanobotContent.TETHERS.get(tier), TETHER_TEMPLATE, tier);
        }

        NanobotEffect[] effects = NanobotEffect.values();
        String[] icons = {"speed", "energy", "item"};
        for (int i = 0; i < effects.length; i++) {
            NanobotEffect effect = effects[i];
            String coreTier = VoidMinersRemastered.TIERS.get(i % VoidMinersRemastered.TIERS.size());
            String icon = effect.isSpecial() ? "item" : icons[i % icons.length];
            DeferredHolder<Block, ?> holder = NanobotContent.MODIFIERS.get(effect);

            TextureMapping mapping = new TextureMapping()
                    .put(TextureSlot.LAYER0, texture("block/_core/" + icon))
                    .put(TextureSlot.LAYER1, texture("block/_core/modifier"))
                    .put(TextureSlot.LAYER2, texture("block/_core/cover"))
                    .put(LAYER3, texture("block/" + coreTier + "/core"));
            Identifier model = QUAD_LAYER.create(modelLocation(holder), mapping, blockModels.modelOutput);
            blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(holder.get(), BlockModelGenerators.plainVariant(model)));
            blockModels.registerSimpleItemModel(holder.get(), model);
        }
    }

    /** horizontalBlock(...) + simpleBlockItem(...): one model rotated by the FACING property, and the block item pointing at it. */
    private static void facingBlock(BlockModelGenerators blockModels, DeferredHolder<Block, ?> holder, ModelTemplate template, String tier) {
        TextureMapping mapping = new TextureMapping().put(SLOT_1, texture("block/" + tier + "/miner"));
        Identifier model = template.create(modelLocation(holder), mapping, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator
                .dispatch(holder.get(), BlockModelGenerators.plainVariant(model))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(holder.get(), model);
    }

    private static Identifier modelLocation(DeferredHolder<Block, ?> holder) {
        return modLoc("block/nanobot/" + holder.getId().getPath());
    }

    private static Identifier modLoc(String path) {
        return Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path);
    }

    private static Material texture(String path) {
        return new Material(modLoc(path));
    }
}
