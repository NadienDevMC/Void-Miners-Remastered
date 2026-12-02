package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

/** Datagen of the mining module (block states, item models, recipes). Lang and tags go through MiningModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class MiningDataGen {
    private MiningDataGen() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();

        generator.addProvider(event.includeClient(), new MiningModelProvider(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeClient(), new MiningItemModelProvider(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeServer(), new Named("Void Miners mining expansion recipes",
                new MiningRecipeProvider(output, event.getLookupProvider())));
        generator.addProvider(event.includeServer(), new MiningMinerRecipeProvider(output));
    }

    /** RecipeProvider#getName is final ("Recipes"); a second one needs another name or datagen fails. */
    private record Named(String name, DataProvider delegate) implements DataProvider {
        @Override
        public CompletableFuture<?> run(CachedOutput output) {
            return delegate.run(output);
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
