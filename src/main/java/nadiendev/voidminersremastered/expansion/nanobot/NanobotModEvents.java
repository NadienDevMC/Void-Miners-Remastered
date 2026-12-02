package nadiendev.voidminersremastered.expansion.nanobot;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteGear;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.ComponentEnergyStorage;

/** Capabilities of the nanobot module: FE input for beacons, FE storage for the gear. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class NanobotModEvents {
    private NanobotModEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, NanobotContent.BEACON_BE.get(),
                (be, side) -> be.getEnergyStorage());

        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new ComponentEnergyStorage(stack, NanobotContent.ENERGY.get(),
                        NaniteGear.capacity(stack), NanobotConfig.get().GEAR_TRANSFER_RATE, NanobotConfig.get().GEAR_TRANSFER_RATE),
                NanobotContent.gearItems().toArray(new Item[0]));
    }
}
