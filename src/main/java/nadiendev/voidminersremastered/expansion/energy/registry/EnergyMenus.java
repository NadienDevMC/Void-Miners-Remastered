package nadiendev.voidminersremastered.expansion.energy.registry;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.menu.VoidBatteryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu types of the energy module. Registered from EnergyModule#register. */
public final class EnergyMenus {
    private EnergyMenus() {}

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, VoidMinersRemastered.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<VoidBatteryMenu>> VOID_BATTERY =
            MENUS.register("void_battery", () -> IMenuTypeExtension.create(VoidBatteryMenu::new));
}
