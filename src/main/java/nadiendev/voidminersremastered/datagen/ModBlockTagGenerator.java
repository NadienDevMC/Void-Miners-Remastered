package nadiendev.voidminersremastered.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.ExpansionModules;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.SolarSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModBlockTagGenerator extends BlockTagsProvider {
    // 26.1.2: ExistingFileHelper is gone; BlockTagsProvider takes (output, lookupProvider, modId).
    public ModBlockTagGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, VoidMinersRemastered.MODID);
    }

    private ElementTagAppender<Block> blocks(TagKey<Block> tag) {
        return new ElementTagAppender<>(this.tag(tag), Block::builtInRegistryHolder);
    }

    @Override
    protected void addTags(HolderLookup.@NotNull Provider pProvider) {
        this.blocks(BlockTags.NEEDS_STONE_TOOL)
                .add(
                        ModBlocks.FRAME_BASE.get(),
                        ModBlocks.STRUCTURE_PANEL.get(),
                        ModBlocks.GLASS_PANEL.get(),
                        ModBlocks.NULL_MOD.get()
                );

        this.blocks(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(
                        ModBlocks.FRAME_BASE.get(),
                        ModBlocks.STRUCTURE_PANEL.get(),
                        ModBlocks.GLASS_PANEL.get(),
                        ModBlocks.NULL_MOD.get()
                );

        List<CrystalSet> allCrystalSets = CrystalSet.sets();
        for (CrystalSet set : allCrystalSets) {
            this.blocks(BlockTags.MINEABLE_WITH_PICKAXE)
                    .add(
                            set.CONTROLLER.get(),
                            set.CRYSTAL_BLOCK.get(),
                            set.FRAME.get(),
                            set.ENERGY_MOD.get(),
                            set.SPEED_MOD.get(),
                            set.ITEM_MOD.get()
                    );

            this.blocks(BlockTags.NEEDS_STONE_TOOL)
                    .add(
                            set.CONTROLLER.get(),
                            set.CRYSTAL_BLOCK.get(),
                            set.FRAME.get(),
                            set.ENERGY_MOD.get(),
                            set.SPEED_MOD.get(),
                            set.ITEM_MOD.get()
                    );

            if (set.CRYSTAL != null) {
                this.blocks(common("storage_blocks/" + set.name + "_block")).add(set.CRYSTAL_BLOCK.get());
            }

            this.blocks(MINER_MODIFIERS)
                    .add(
                            set.ENERGY_MOD.get(),
                            set.SPEED_MOD.get(),
                            set.ITEM_MOD.get()
                    );
        }

        List<SolarSet> allSolarSets = SolarSet.sets();
        for (SolarSet set : allSolarSets) {
            this.blocks(BlockTags.MINEABLE_WITH_PICKAXE)
                    .add(
                            set.CONTROLLER.get(),
                            set.CRYSTAL_BLOCK.get(),
                            set.FRAME.get(),
                            set.EFFICIENCY_MOD.get(),
                            set.WEATHER_MOD.get()
                    );

            this.blocks(BlockTags.NEEDS_STONE_TOOL)
                    .add(
                            set.CONTROLLER.get(),
                            set.CRYSTAL_BLOCK.get(),
                            set.FRAME.get(),
                            set.EFFICIENCY_MOD.get(),
                            set.WEATHER_MOD.get()
                    );

            if (set.CRYSTAL != null) {
                this.blocks(common("storage_blocks/solar_" + set.name + "_block")).add(set.CRYSTAL_BLOCK.get());
            }

            this.blocks(SOLAR_MODIFIERS)
                    .add(
                            set.EFFICIENCY_MOD.get(),
                            set.WEATHER_MOD.get()
                    );
        }

        this.blocks(MINER_MODIFIERS).add(ModBlocks.NULL_MOD.get());

        this.blocks(SOLAR_MODIFIERS).add(ModBlocks.NULL_MOD.get());

        ExpansionModules.forEach(module -> module.addBlockTags((tag, block) -> this.blocks(tag).add(block)));
    }

    public static final TagKey<Block> MINER_MODIFIERS = create("miner_modifiers");
    public static final TagKey<Block> SOLAR_MODIFIERS = create("solar_modifiers");

    private static TagKey<Block> common(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", path));
    }

    private static TagKey<Block> create(String pName) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, pName));
    }
}
