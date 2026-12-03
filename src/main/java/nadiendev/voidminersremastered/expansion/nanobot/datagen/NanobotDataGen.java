package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Datagen of the nanobot module (blockstates, models, recipes). Lang and tags go through the ExpansionModule hooks. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class NanobotDataGen {
    private NanobotDataGen() {}

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        event.createProvider(NanobotBlockStateProvider::new);
        event.createProvider(NanobotItemModelProvider::new);
        event.createProvider(NanobotRecipeProvider.Runner::new);
    }
}
