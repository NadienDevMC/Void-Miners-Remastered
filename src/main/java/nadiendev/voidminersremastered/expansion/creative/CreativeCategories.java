package nadiendev.voidminersremastered.expansion.creative;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.SolarSet;
import nadiendev.voidminersremastered.world.block.MinerControllerBlock;
import nadiendev.voidminersremastered.world.block.ModifierBlock;
import nadiendev.voidminersremastered.world.block.SolarControllerBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.HashSet;
import java.util.Set;

/**
 * Single classifier item -> creative sub-category. Anything not matched falls back to General.
 * <p>
 * Core content is classified by class / known blocks. The module content (energy, nanobot, mining) is
 * classified by REGISTRY NAME so this class has no compile-time dependency on the module packages
 * (the lead replaces the name rules by the 1.21.1 class rules once the modules are ported).
 */
public final class CreativeCategories {
    private CreativeCategories() {}

    private static Set<Block> minerFrames;
    private static Set<Block> solarFrames;
    private static Set<Block> knownGeneral;
    private static final Set<Item> WARNED = new HashSet<>();

    public static CreativeCategory of(Item item) {
        if (!(item instanceof BlockItem blockItem)) {
            return CreativeCategory.GENERAL; // standalone items always live in General
        }
        initSets();
        Block block = blockItem.getBlock();

        if (minerFrames.contains(block)) return CreativeCategory.MINERS;
        if (solarFrames.contains(block)) return CreativeCategory.SOLAR_PANELS;

        if (block instanceof SolarControllerBlock) return CreativeCategory.SOLAR_PANELS;

        // Module content (matched by registry path, see class comment).
        CreativeCategory byName = byRegistryName(BuiltInRegistries.BLOCK.getKey(block).getPath());
        if (byName != null) return byName;

        if (block instanceof MinerControllerBlock) return CreativeCategory.MINERS;
        if (block instanceof ModifierBlock modifier) {
            return switch (modifier.getType()) {
                case ENERGY, SPEED, ITEM -> CreativeCategory.MINER_UPGRADES;
                case EFFICIENCY, WEATHER -> CreativeCategory.SOLAR_UPGRADES;
                case NULL -> CreativeCategory.GENERAL;
            };
        }

        if (!knownGeneral.contains(block) && WARNED.add(item)) {
            VoidMinersRemastered.LOGGER.warn("[creative categories] {} fell to the General fallback (no rule matched)",
                    BuiltInRegistries.ITEM.getKey(item));
        }
        return CreativeCategory.GENERAL;
    }

    private static CreativeCategory byRegistryName(String path) {
        if (path.endsWith("_void_resourceful_laser")
                || path.equals("stone_modifier") || path.equals("botanic_modifier") || path.equals("mob_drops_modifier")) {
            return CreativeCategory.LASERS;
        }
        if (path.endsWith("_tempest_collector") || path.endsWith("_ion_siphon") || path.endsWith("_rainfall_condenser")
                || path.equals("storm_conduit") || path.equals("storm_spire")) {
            return CreativeCategory.GENERATORS;
        }
        if (path.endsWith("_void_reservoir") || path.equals("void_cell")) {
            return CreativeCategory.STORAGE_WIRELESS;
        }
        if (path.endsWith("_coolant_vent")) {
            return CreativeCategory.COOLING;
        }
        if (path.endsWith("_nanite_spire") || path.endsWith("_nanite_tether")
                || (path.startsWith("nanite_") && path.endsWith("_modifier"))) {
            return CreativeCategory.NANOBOTS;
        }
        return null;
    }

    private static void initSets() {
        if (minerFrames != null) return;
        Set<Block> miner = new HashSet<>();
        Set<Block> solar = new HashSet<>();
        Set<Block> general = new HashSet<>();
        general.add(ModBlocks.FRAME_BASE.get());
        general.add(ModBlocks.STRUCTURE_PANEL.get());
        general.add(ModBlocks.GLASS_PANEL.get());
        general.add(ModBlocks.NULL_MOD.get());
        for (CrystalSet set : CrystalSet.sets()) {
            miner.add(set.FRAME.get());
            general.add(set.CRYSTAL_BLOCK.get());
        }
        for (SolarSet set : SolarSet.sets()) {
            solar.add(set.FRAME.get());
            general.add(set.CRYSTAL_BLOCK.get());
        }
        minerFrames = miner;
        solarFrames = solar;
        knownGeneral = general;
    }
}
