package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.data.recipes.RecipeProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

/**
 * Datagen of the mining module (block states, item models, recipes, miner output tables).
 * Lang and tags go through the MiningModule hooks.
 */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class MiningDataGen {
    private MiningDataGen() {}

    @SubscribeEvent
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.add(RecipeProvider.asBootstrap(MiningRecipeProvider::new));
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(MiningModelProvider::new);
        event.createProvider(MiningMinerRecipeProvider::new);
    }
}
