package nadiendev.voidminersremastered.expansion.energy.common;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.HandlerItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Charges the energy items of a player (hotbar, main inventory, armour, offhand and Curios slots when Curios is
 * installed) from a battery buffer, like Flux Networks does with its player inventory charging options.
 * Curios is a soft dependency reached by reflection.
 */
@SuppressWarnings("removal") // Curios still hands out the legacy IItemHandler
public final class WirelessCharger {
    private static boolean curiosChecked = false;
    private static Method getInventory;
    private static Method getEquipped;

    private WirelessCharger() {}

    /** Sends up to budget FE from the buffer to the player's items. Returns what was used. */
    public static long charge(ServerPlayer player, LongEnergyBuffer buffer, long budget) {
        EnergyConfig config = EnergyConfig.get();
        budget = Math.min(budget, config.wirelessMaxPerPlayerPerTick);
        if (budget <= 0 || buffer.getLongEnergy() <= 0) return 0;

        List<EnergyHandler> targets = collect(player, config);
        if (targets.isEmpty()) return 0;
        if ("LOWEST_PERCENT_FIRST".equalsIgnoreCase(config.wirelessPriority)) {
            targets.sort(Comparator.comparingDouble(storage -> {
                long max = storage.getCapacityAsLong();
                return max <= 0 ? 1.0 : (double) storage.getAmountAsLong() / max;
            }));
        }

        long used = 0;
        for (EnergyHandler target : targets) {
            if (used >= budget || buffer.getLongEnergy() <= 0) break;
            used += EnergyUtil.send(buffer, target, Math.min(config.wirelessMaxPerItemPerTick, budget - used));
        }
        return used;
    }

    private static List<EnergyHandler> collect(ServerPlayer player, EnergyConfig config) {
        List<EnergyHandler> targets = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            boolean allowed;
            if (slot < 9) allowed = config.chargeHotbar;
            else if (slot < 36) allowed = config.chargeMain;
            else if (slot < 40) allowed = config.chargeArmor;
            else allowed = config.chargeOffhand;
            if (allowed) add(targets, EnergyUtil.itemEnergy(player, slot));
        }
        if (config.chargeCurios) collectCurios(player, targets);
        return targets;
    }

    private static void add(List<EnergyHandler> targets, EnergyHandler storage) {
        if (storage != null && EnergyUtil.canReceive(storage)) targets.add(storage);
    }

    private static void collectCurios(ServerPlayer player, List<EnergyHandler> targets) {
        if (!curiosChecked) {
            curiosChecked = true;
            if (ModList.get().isLoaded("curios")) {
                try {
                    Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                    getInventory = api.getMethod("getCuriosInventory", LivingEntity.class);
                    Class<?> handler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                    getEquipped = handler.getMethod("getEquippedCurios");
                } catch (ReflectiveOperationException | LinkageError e) {
                    VoidMinersRemastered.LOGGER.warn("Curios is installed but its API could not be reached, Curios slots will not be charged: {}", e.toString());
                    getInventory = null;
                    getEquipped = null;
                }
            }
        }
        if (getInventory == null || getEquipped == null) return;
        try {
            Object result = getInventory.invoke(null, player);
            if (result instanceof Optional<?> optional && optional.isPresent()) {
                Object equipped = getEquipped.invoke(optional.get());
                if (equipped instanceof ResourceHandler<?> raw) {
                    @SuppressWarnings("unchecked")
                    ResourceHandler<ItemResource> items = (ResourceHandler<ItemResource>) raw;
                    for (int slot = 0; slot < items.size(); slot++) {
                        if (items.getResource(slot).isEmpty()) continue;
                        add(targets, new HandlerItemAccess(items, slot).getCapability(Capabilities.Energy.ITEM));
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            getInventory = null;
            VoidMinersRemastered.LOGGER.warn("Curios charging disabled after an error: {}", e.toString());
        }
    }
}
