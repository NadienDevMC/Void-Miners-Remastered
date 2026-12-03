package nadiendev.voidminersremastered.datagen.loot;

import nadiendev.voidminersremastered.init.ModBlocks;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Set;
import java.util.stream.Collectors;

public class ModBlockLootTables extends BlockLootSubProvider {
    public ModBlockLootTables(LootTableSubProvider.Context context) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), context);
    }

    @Override
    protected void generate() {
        ModBlocks.BLOCKS.getEntries().stream()
            .map(DeferredHolder::value)
            .forEach(this::dropSelf);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream()
            .map(DeferredHolder::value)
            .collect(Collectors.toList());
    }
}