package nadiendev.voidminersremastered.expansion.mining.client;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.client.render.block.MinerControllerBER;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = VoidMinersRemastered.MODID, value = Dist.CLIENT)
public final class MiningClientEvents {
    private MiningClientEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // same beam / structure preview as the Void Miner
        event.registerBlockEntityRenderer(MiningContent.LASER_BE.get(), MinerControllerBER::new);
    }
}
