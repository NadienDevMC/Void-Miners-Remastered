package nadiendev.voidminersremastered.datagen;

import nadiendev.voidminersremastered.datagen.loot.ModBlockLootTables;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

/** 26.3: loot tables are bootstrapped into the LOOT_TABLE datapack registry (GatherDataRegistryEntriesEvent). */
public class ModLootTableProvider {
    public static LootTableProvider.SubProviderEntry entry() {
        return new LootTableProvider.SubProviderEntry(ModBlockLootTables::new, LootContextParamSets.BLOCK);
    }
}
