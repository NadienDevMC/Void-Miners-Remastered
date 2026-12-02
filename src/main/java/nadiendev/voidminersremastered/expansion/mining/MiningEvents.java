package nadiendev.voidminersremastered.expansion.mining;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.network.MiningConfigPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Capabilities, network and config sync of the mining module. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class MiningEvents {
    private MiningEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Void Resourceful Laser: same capabilities as the Void Miner
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, MiningContent.LASER_BE.get(), (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MiningContent.LASER_BE.get(), (be, side) -> be.getItemHandler());
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToClient(MiningConfigPayload.TYPE, MiningConfigPayload.STREAM_CODEC, MiningConfigPayload::handle);
    }

    /** Fires on login and after /reload (which also reloads voidminers-mining.json5). */
    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MiningConfigPayload payload = new MiningConfigPayload(MiningConfig.toJson());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }
}
