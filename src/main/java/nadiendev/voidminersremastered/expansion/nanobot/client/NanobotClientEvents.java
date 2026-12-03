package nadiendev.voidminersremastered.expansion.nanobot.client;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = VoidMinersRemastered.MODID, value = Dist.CLIENT)
public final class NanobotClientEvents {
    private NanobotClientEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(NanobotContent.BEACON_BE.get(), NanobotBeaconBER::new);
    }
}
