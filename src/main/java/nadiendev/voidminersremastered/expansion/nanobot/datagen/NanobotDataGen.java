package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

/** Datagen of the nanobot module (blockstates, models, recipes). Lang and tags go through the ExpansionModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class NanobotDataGen {
    private NanobotDataGen() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        generator.addProvider(event.includeClient(), new NanobotBlockStateProvider(output, helper));
        generator.addProvider(event.includeClient(), new NanobotItemModelProvider(output, helper));
        generator.addProvider(event.includeServer(), new Named(new NanobotRecipeProvider(output, lookup), "Void Miners Nanobot Recipes"));
    }

    /** RecipeProvider#getName is final, so the recipe provider is wrapped to get a unique name. */
    private record Named(DataProvider inner, String name) implements DataProvider {
        @Override
        public CompletableFuture<?> run(CachedOutput output) {
            return inner.run(output);
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
