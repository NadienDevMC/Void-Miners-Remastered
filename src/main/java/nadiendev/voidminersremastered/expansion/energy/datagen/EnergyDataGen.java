package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.data.recipes.RecipeProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

/** Own datagen providers (unique names) for block states, models and recipes. Lang and tags go through EnergyModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class EnergyDataGen {
    private EnergyDataGen() {}

    @SubscribeEvent
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.add(RecipeProvider.asBootstrap(EnergyRecipeProvider::new));
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(EnergyBlockStateProvider::new);
        event.createProvider(EnergyItemModelProvider::new);
    }
}
