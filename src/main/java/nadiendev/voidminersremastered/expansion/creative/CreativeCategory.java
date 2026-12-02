package nadiendev.voidminersremastered.expansion.creative;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Sub-tabs of the VoidMiners creative tab, in display order (General first and default). */
public enum CreativeCategory {
    GENERAL("general", "General", "General", "frame_base"),
    SOLAR_PANELS("solar_panels", "Solar Panels", "Paneles Solares", "solar_rubetine_panel"),
    SOLAR_UPGRADES("solar_upgrades", "Solar Upgrades", "Mejoras Solares", "solar_rubetine_efficiency_modifier"),
    MINERS("miners", "Miners", "Mineros", "rubetine_miner"),
    MINER_UPGRADES("miner_upgrades", "Miner Upgrades", "Mejoras Mineros", "rubetine_speed_modifier"),
    LASERS("lasers", "Lasers", "Lasers", "rubetine_void_resourceful_laser"),
    GENERATORS("generators", "Generators", "Generadores", "rubetine_tempest_collector"),
    STORAGE_WIRELESS("storage_wireless", "Storage", "Acumuladores", "rubetine_void_reservoir"),
    NANOBOTS("nanobots", "Nanobots", "Nanobots", "rubetine_nanite_spire"),
    COOLING("cooling", "Cooling", "Enfriadores", "hydro_coolant_vent");

    public final String id;
    public final String nameEn;
    public final String nameEs;
    private final String iconItemId;

    CreativeCategory(String id, String nameEn, String nameEs, String iconItemId) {
        this.id = id;
        this.nameEn = nameEn;
        this.nameEs = nameEs;
        this.iconItemId = iconItemId;
    }

    public String langKey() {
        return "creativecategory." + VoidMinersRemastered.MODID + "." + id;
    }

    public Component title() {
        return Component.translatable(langKey());
    }

    public ItemStack icon() {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, iconItemId));
        return new ItemStack(item == Items.AIR ? Items.BARRIER : item);
    }
}
