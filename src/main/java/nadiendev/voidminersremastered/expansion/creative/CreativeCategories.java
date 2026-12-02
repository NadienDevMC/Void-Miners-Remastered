package nadiendev.voidminersremastered.expansion.creative;

import nadiendev.voidminersremastered.expansion.mining.laser.KindModifierBlock;
import nadiendev.voidminersremastered.expansion.mining.laser.VoidResourcefulLaserBlock;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyControllerBlock;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyPartBlock;
import nadiendev.voidminersremastered.expansion.energy.block.TempestModifierBlock;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotEffectModifierBlock;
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

/** Single classifier item -> creative sub-category. Anything not matched falls back to General. */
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
        if (block instanceof VoidResourcefulLaserBlock || block instanceof KindModifierBlock) return CreativeCategory.LASERS;
        if (block instanceof MinerControllerBlock) return CreativeCategory.MINERS;
        if (block instanceof ModifierBlock modifier) {
            return switch (modifier.getType()) {
                case ENERGY, SPEED, ITEM -> CreativeCategory.MINER_UPGRADES;
                case EFFICIENCY, WEATHER -> CreativeCategory.SOLAR_UPGRADES;
                case NULL -> CreativeCategory.GENERAL;
            };
        }
        if (block instanceof EnergyControllerBlock controller) {
            return controller.getKind().generator ? CreativeCategory.GENERATORS : CreativeCategory.STORAGE_WIRELESS;
        }
        if (block instanceof TempestModifierBlock) return CreativeCategory.GENERATORS;
        if (block instanceof EnergyPartBlock part) {
            return part.getFeatureKey().equals("void_reservoir") ? CreativeCategory.STORAGE_WIRELESS : CreativeCategory.GENERATORS;
        }
        if (block instanceof CoolingBlock) return CreativeCategory.COOLING;
        if (block instanceof NanobotBeaconBlock || block instanceof NanobotEffectModifierBlock) {
            return CreativeCategory.NANOBOTS;
        }

        if (!knownGeneral.contains(block) && WARNED.add(item)) {
            VoidMinersRemastered.LOGGER.warn("[creative categories] {} fell to the General fallback (no rule matched)",
                    BuiltInRegistries.ITEM.getKey(item));
        }
        return CreativeCategory.GENERAL;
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
