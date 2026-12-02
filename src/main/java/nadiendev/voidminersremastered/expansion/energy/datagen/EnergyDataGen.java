package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Own datagen providers (unique names) for block states, models and recipes. Lang and tags go through EnergyModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class EnergyDataGen {
    private EnergyDataGen() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();

        generator.addProvider(event.includeClient(), new EnergyBlockStateProvider(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeClient(), new EnergyItemModelProvider(output, event.getExistingFileHelper()));
        generator.addProvider(event.includeServer(), EnergyRecipeProvider.named(output, event.getLookupProvider()));
    }
}
