package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.data.recipes.RecipeProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

/** Datagen of the nanobot module (blockstates, models, recipes). Lang and tags go through the ExpansionModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class NanobotDataGen {
    private NanobotDataGen() {}

    @SubscribeEvent
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.add(RecipeProvider.asBootstrap(NanobotRecipeProvider::new));
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(NanobotBlockStateProvider::new);
        event.createProvider(NanobotItemModelProvider::new);
    }
}
