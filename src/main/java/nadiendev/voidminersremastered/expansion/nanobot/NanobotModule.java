package nadiendev.voidminersremastered.expansion.nanobot;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.ExpansionModule;
import nadiendev.voidminersremastered.expansion.nanobot.multiblock.NanobotMultiblocks;
import nadiendev.voidminersremastered.init.ModBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Nanite Spires (area beacons), Nanite Tethers (personal beacons), nanite effect modifiers,
 * Nanite Weave armor + Nanite Excavator with modules.
 */
public class NanobotModule implements ExpansionModule {
    @Override
    public boolean ownsModels(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id).map(NanobotContent::ownsBlock).orElse(false)
                || BuiltInRegistries.ITEM.getOptional(id).map(NanobotContent::ownsItem).orElse(false);
    }

    public static final TagKey<Block> NANOBOT_MODIFIERS =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "nanobot_modifiers"));

    @Override
    public String id() {
        return "nanobot";
    }

    @Override
    public void declareFeatures() {
        FeatureConfig.declare("nanobot_beacon_area");
        FeatureConfig.declare("nanobot_beacon_personal");
        for (String tier : VoidMinersRemastered.TIERS) {
            FeatureConfig.declare("nanobot_beacon_area." + tier);
            FeatureConfig.declare("nanobot_beacon_personal." + tier);
        }
        FeatureConfig.declare("nanobot_effect");
        for (NanobotEffect effect : NanobotEffect.values()) {
            FeatureConfig.declare(effect.featureKey());
        }
        FeatureConfig.declare("nanobot_gear");
        FeatureConfig.declare("nanobot_gear.armor");
        FeatureConfig.declare("nanobot_gear.excavator");
        FeatureConfig.declare("nanobot_gear.modules");
        FeatureConfig.declare("nanobot_gear.wireless_charging");
    }

    @Override
    public void loadConfig() {
        NanobotConfig.load();
    }

    @Override
    public void register(IEventBus modBus) {
        NanobotContent.init(modBus);
    }

    @Override
    public void commonSetup() {
        NanobotMultiblocks.init();
    }

    // ---------------------------------------------------------------- tags

    private static List<Block> allBlocks() {
        List<Block> blocks = new ArrayList<>();
        NanobotContent.SPIRES.values().forEach(holder -> blocks.add(holder.get()));
        NanobotContent.TETHERS.values().forEach(holder -> blocks.add(holder.get()));
        NanobotContent.MODIFIERS.values().forEach(holder -> blocks.add(holder.get()));
        return blocks;
    }

    @Override
    public void addBlockTags(BiConsumer<TagKey<Block>, Block> add) {
        for (Block block : allBlocks()) {
            add.accept(BlockTags.MINEABLE_WITH_PICKAXE, block);
            add.accept(BlockTags.NEEDS_STONE_TOOL, block);
        }
        for (DeferredHolder<Block, ?> holder : NanobotContent.MODIFIERS.values()) {
            add.accept(NANOBOT_MODIFIERS, holder.get());
        }
        add.accept(NANOBOT_MODIFIERS, ModBlocks.NULL_MOD.get());
    }

    @Override
    public void addItemTags(BiConsumer<TagKey<Item>, Item> add) {
        Item helmet = NanobotContent.ARMOR.get("helmet").get();
        Item chestplate = NanobotContent.ARMOR.get("chestplate").get();
        Item leggings = NanobotContent.ARMOR.get("leggings").get();
        Item boots = NanobotContent.ARMOR.get("boots").get();
        add.accept(ItemTags.HEAD_ARMOR, helmet);
        add.accept(ItemTags.CHEST_ARMOR, chestplate);
        add.accept(ItemTags.LEG_ARMOR, leggings);
        add.accept(ItemTags.FOOT_ARMOR, boots);
        add.accept(ItemTags.HEAD_ARMOR_ENCHANTABLE, helmet);
        add.accept(ItemTags.CHEST_ARMOR_ENCHANTABLE, chestplate);
        add.accept(ItemTags.LEG_ARMOR_ENCHANTABLE, leggings);
        add.accept(ItemTags.FOOT_ARMOR_ENCHANTABLE, boots);
        for (Item armor : List.of(helmet, chestplate, leggings, boots)) {
            add.accept(ItemTags.ARMOR_ENCHANTABLE, armor);
            add.accept(ItemTags.EQUIPPABLE_ENCHANTABLE, armor);
        }
        Item excavator = NanobotContent.EXCAVATOR.get();
        add.accept(ItemTags.MINING_ENCHANTABLE, excavator);
        add.accept(ItemTags.MINING_LOOT_ENCHANTABLE, excavator);
    }

    // ---------------------------------------------------------------- translations

    @Override
    public void addTranslations(String lang, BiConsumer<String, String> add) {
        boolean es = lang.equals("es");
        String prefix = "block." + VoidMinersRemastered.MODID + ".";
        String itemPrefix = "item." + VoidMinersRemastered.MODID + ".";

        for (String tier : VoidMinersRemastered.TIERS) {
            String tierName = Character.toUpperCase(tier.charAt(0)) + tier.substring(1);
            add.accept(prefix + tier + "_nanite_spire", es ? "Aguja de Nanitos de " + tierName : tierName + " Nanite Spire");
            add.accept(prefix + tier + "_nanite_tether", es ? "Enlace de Nanitos de " + tierName : tierName + " Nanite Tether");
        }
        for (NanobotEffect effect : NanobotEffect.values()) {
            String name = es ? effect.spanishName : effect.englishName;
            add.accept(prefix + effect.blockId(), es ? "Modificador de Nanitos: " + name : name + " Nanite Modifier");
            add.accept("nanobot_effect." + VoidMinersRemastered.MODID + "." + effect.id, name);
        }

        Map<String, String[]> armorNames = Map.of(
                "helmet", new String[]{"Nanite Weave Helmet", "Casco de Tejido de Nanitos"},
                "chestplate", new String[]{"Nanite Weave Chestplate", "Peto de Tejido de Nanitos"},
                "leggings", new String[]{"Nanite Weave Leggings", "Grebas de Tejido de Nanitos"},
                "boots", new String[]{"Nanite Weave Boots", "Botas de Tejido de Nanitos"});
        armorNames.forEach((piece, names) -> add.accept(itemPrefix + "nanite_weave_" + piece, names[es ? 1 : 0]));
        add.accept(itemPrefix + "nanite_excavator", es ? "Excavadora de Nanitos" : "Nanite Excavator");
        add.accept(itemPrefix + "nanite_capacitor_cell", es ? "Celda Capacitora de Nanitos" : "Nanite Capacitor Cell");
        add.accept(itemPrefix + "nanite_excavation_lattice", es ? "Red de Excavación de Nanitos" : "Nanite Excavation Lattice");

        String t = "tooltip." + VoidMinersRemastered.MODID + ".";
        String msg = "client_message." + VoidMinersRemastered.MODID + ".";
        if (es) {
            add.accept(t + "nanite_spire.description", "Aplica sus efectos a todos los jugadores dentro de un cubo alrededor de la estructura.");
            add.accept(t + "nanite_spire.radius", "Radio: %s bloques (cubo)");
            add.accept(t + "nanite_tether.description", "Aplica sus efectos solo a quien colocó el controlador, sin límite de distancia ni de dimensión.");
            add.accept(t + "nanite_tether.chunk_loaded", "Solo funciona mientras el chunk del enlace esté cargado.");
            add.accept(t + "nanite_tether.charging", "Recarga de forma inalámbrica el equipo de nanitos de su dueño.");
            add.accept(t + "nanite_beacon.max_level", "Nivel máximo de efecto: %s");
            add.accept(t + "nanite_beacon.consumption", "Consumo: %s FE/t + %s FE/t por modificador activo");
            add.accept(t + "nanite_beacon.capacity", "Capacidad de energía: %s FE");
            add.accept(t + "nanite_beacon.status.no_power", "Sin energía");
            add.accept(t + "nanite_beacon.status.overheated", "Sobrecalentado");
            add.accept(t + "nanite_beacon.status.no_owner", "Sin dueño (vuelve a colocar el controlador)");
            add.accept(t + "nanite_beacon.show_structure", "Agáchate y haz clic derecho para ver la guía de la estructura.");
            add.accept(t + "nanite_beacon.usage", "Consumo: %s FE/t");
            add.accept(t + "nanite_beacon.owner", "Dueño: %s");
            add.accept(t + "nanite_beacon.radius", "Radio: %s bloques");
            add.accept(t + "nanite_beacon.no_effects", "Sin modificadores de efecto.");
            add.accept(t + "nanite_beacon.capped", " (%s colocados, limitado por el nivel)");
            add.accept(t + "nanite_beacon.null_modifiers", "Modificadores nulos: %s");
            add.accept(t + "nanite_modifier.effect", "Efecto: %s");
            add.accept(t + "nanite_modifier.stacking", "Cada copia suma un nivel (máx. %s, también limitado por el nivel de la estructura).");
            add.accept(t + "nanite_modifier.cost", "+%s FE/t mientras está activo");
            add.accept(t + "nanite_gear.energy", "Energía: %s / %s FE");
            add.accept(t + "nanite_gear.capacity_modules", "Celdas capacitoras: %s / %s");
            add.accept(t + "nanite_gear.area_modules", "Redes de excavación: %s / %s");
            add.accept(t + "nanite_gear.wireless", "Se recarga desde el Enlace de Nanitos de su dueño.");
            add.accept(t + "nanite_armor.absorb", "Absorbe el %s%% del daño recibido (%s FE por punto).");
            add.accept(t + "nanite_excavator.area", "Minado en área: %sx%s (agáchate para un solo bloque).");
            add.accept(t + "nanite_excavator.cost", "%s FE por bloque");
            add.accept(t + "nanite_module.area", "Aumenta en 1 el radio de minado de la Excavadora de Nanitos (máx. %s).");
            add.accept(t + "nanite_module.capacity", "+%s FE de capacidad para equipo de nanitos (máx. %s).");
            add.accept(t + "nanite_module.howto", "Sostén el equipo en la mano secundaria y usa el módulo para instalarlo.");
            add.accept(msg + "nanite_module.installed", "Módulo instalado en %s");
            add.accept(msg + "nanite_module.full", "No caben más módulos de este tipo.");
            add.accept(msg + "nanite_module.incompatible", "Este módulo no sirve para ese objeto.");
        } else {
            add.accept(t + "nanite_spire.description", "Applies its effects to every player inside a cube around the structure.");
            add.accept(t + "nanite_spire.radius", "Radius: %s blocks (cube)");
            add.accept(t + "nanite_tether.description", "Applies its effects only to whoever placed the controller, with no distance or dimension limit.");
            add.accept(t + "nanite_tether.chunk_loaded", "Only works while the tether's chunk is loaded.");
            add.accept(t + "nanite_tether.charging", "Wirelessly recharges its owner's nanite gear.");
            add.accept(t + "nanite_beacon.max_level", "Max effect level: %s");
            add.accept(t + "nanite_beacon.consumption", "Usage: %s FE/t + %s FE/t per active modifier");
            add.accept(t + "nanite_beacon.capacity", "Energy capacity: %s FE");
            add.accept(t + "nanite_beacon.status.no_power", "No power");
            add.accept(t + "nanite_beacon.status.overheated", "Overheated");
            add.accept(t + "nanite_beacon.status.no_owner", "No owner (place the controller again)");
            add.accept(t + "nanite_beacon.show_structure", "Sneak + right click to show the structure guide.");
            add.accept(t + "nanite_beacon.usage", "Usage: %s FE/t");
            add.accept(t + "nanite_beacon.owner", "Owner: %s");
            add.accept(t + "nanite_beacon.radius", "Radius: %s blocks");
            add.accept(t + "nanite_beacon.no_effects", "No effect modifiers.");
            add.accept(t + "nanite_beacon.capped", " (%s placed, capped by the tier)");
            add.accept(t + "nanite_beacon.null_modifiers", "Null modifiers: %s");
            add.accept(t + "nanite_modifier.effect", "Effect: %s");
            add.accept(t + "nanite_modifier.stacking", "Each copy adds one level (max %s, also capped by the structure tier).");
            add.accept(t + "nanite_modifier.cost", "+%s FE/t while active");
            add.accept(t + "nanite_gear.energy", "Energy: %s / %s FE");
            add.accept(t + "nanite_gear.capacity_modules", "Capacitor cells: %s / %s");
            add.accept(t + "nanite_gear.area_modules", "Excavation lattices: %s / %s");
            add.accept(t + "nanite_gear.wireless", "Recharges from its owner's Nanite Tether.");
            add.accept(t + "nanite_armor.absorb", "Absorbs %s%% of incoming damage (%s FE per point).");
            add.accept(t + "nanite_excavator.area", "Area mining: %sx%s (sneak for a single block).");
            add.accept(t + "nanite_excavator.cost", "%s FE per block");
            add.accept(t + "nanite_module.area", "Adds 1 to the Nanite Excavator's mining radius (max %s).");
            add.accept(t + "nanite_module.capacity", "+%s FE capacity for nanite gear (max %s).");
            add.accept(t + "nanite_module.howto", "Hold the gear in your off hand and use the module to install it.");
            add.accept(msg + "nanite_module.installed", "Module installed in %s");
            add.accept(msg + "nanite_module.full", "No room for more modules of this type.");
            add.accept(msg + "nanite_module.incompatible", "This module does not fit that item.");
        }
    }
}
