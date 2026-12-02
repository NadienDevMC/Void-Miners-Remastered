package nadiendev.voidminersremastered.expansion.energy.event;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.block.entity.VoidReservoirBE;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.common.world.chunk.TicketSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Chunk tickets of the Void Battery cards (owner = battery position). The battery asks for / releases its
 * tickets itself; on world load tickets whose battery is gone, has no card or has its feature disabled are dropped.
 */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class BatteryChunkLoader {
    public static final TicketController CONTROLLER = new TicketController(
            ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "void_battery"),
            BatteryChunkLoader::validate);

    private BatteryChunkLoader() {}

    @SubscribeEvent
    public static void registerControllers(RegisterTicketControllersEvent event) {
        event.register(CONTROLLER);
    }

    private static void validate(ServerLevel level, TicketHelper helper) {
        List<BlockPos> invalid = new ArrayList<>();
        for (Map.Entry<BlockPos, TicketSet> entry : helper.getBlockTickets().entrySet()) {
            BlockPos pos = entry.getKey();
            boolean valid = level.getBlockEntity(pos) instanceof VoidReservoirBE battery
                    && battery.wantsChunkLoading()
                    && FeatureConfig.isEnabled("wireless");
            if (!valid) invalid.add(pos);
        }
        invalid.forEach(helper::removeAllTickets);
    }
}
