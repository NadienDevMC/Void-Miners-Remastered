package nadiendev.voidminersremastered.expansion.energy.client;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyMenus;

@EventBusSubscriber(modid = VoidMinersRemastered.MODID, value = Dist.CLIENT)
public final class EnergyClientEvents {
    private EnergyClientEvents() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EnergyMenus.VOID_BATTERY.get(), VoidBatteryScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(EnergyBlockEntities.TEMPEST_COLLECTOR.get(), EnergyMultiblockBER::new);
        event.registerBlockEntityRenderer(EnergyBlockEntities.VOID_RESERVOIR.get(), EnergyMultiblockBER::new);
    }
}
