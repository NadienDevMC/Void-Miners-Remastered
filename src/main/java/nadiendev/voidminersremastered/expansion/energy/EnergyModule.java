package nadiendev.voidminersremastered.expansion.energy;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.datagen.ModBlockTagGenerator;
import nadiendev.voidminersremastered.expansion.ExpansionModule;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.datagen.EnergyLang;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyMultiblocks;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlockEntities;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyItems;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyMenus;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Generation (Tempest Collector), Void Battery (with wireless player charging and upgrade cards)
 * and the coolant vents (HeatApi).
 * Config: config/voidminers-energy.json5.
 */
public class EnergyModule implements ExpansionModule {
    /** Modifier slots of the nanobot beacons (filled by the nanobot module; cooling vents are added here). */
    public static final TagKey<Block> NANOBOT_MODIFIERS =
            BlockTags.create(Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "nanobot_modifiers"));

    private Set<Identifier> ownedModelIds;

    @Override
    public String id() {
        return "energy";
    }

    @Override
    public void declareFeatures() {
        for (MachineKind kind : MachineKind.values()) {
            FeatureConfig.declare(kind.id);
            for (String tier : VoidMinersRemastered.TIERS) {
                FeatureConfig.declare(kind.featureKey(tier));
            }
        }
        FeatureConfig.declare(HeatApi.FEATURE, false); // maintenance/cooling is OFF by default; enable "cooling" in config/voidminers-features.json5
        for (CoolingBlock.Grade grade : CoolingBlock.Grade.values()) {
            FeatureConfig.declare(grade.featureKey());
        }
        FeatureConfig.declare("wireless");
        FeatureConfig.declare("wireless.infinite_range_card");
        FeatureConfig.declare("wireless.dimensional_card");
    }

    @Override
    public void loadConfig() {
        EnergyConfig.load();
    }

    @Override
    public void register(IEventBus modBus) {
        EnergyBlocks.init();
        EnergyItems.init();
        EnergyMenus.MENUS.register(modBus);
        EnergyBlockEntities.init();
        EnergyBlocks.bindFeatures();
        EnergyItems.bindFeatures();
    }

    @Override
    public void commonSetup() {
        EnergyMultiblocks.init();
    }


    @Override
    public boolean ownsModels(Identifier id) {
        if (ownedModelIds == null) {
            Set<Identifier> ids = new HashSet<>();
            EnergyBlocks.all().forEach(holder -> ids.add(holder.getId()));
            ids.add(EnergyItems.INFINITE_RANGE_CARD.getId());
            ids.add(EnergyItems.DIMENSIONAL_CARD.getId());
            ownedModelIds = ids;
        }
        return ownedModelIds.contains(id);
    }
    @Override
    public void addTranslations(String lang, BiConsumer<String, String> add) {
        EnergyLang.add(lang, add);
    }

    @Override
    public void addBlockTags(BiConsumer<TagKey<Block>, Block> add) {
        for (DeferredHolder<Block, ? extends Block> holder : EnergyBlocks.all()) {
            add.accept(BlockTags.MINEABLE_WITH_PICKAXE, holder.get());
            add.accept(BlockTags.NEEDS_STONE_TOOL, holder.get());
        }
        for (DeferredHolder<Block, CoolingBlock> holder : EnergyBlocks.COOLANT_VENTS.values()) {
            add.accept(ModBlockTagGenerator.MINER_MODIFIERS, holder.get());
            add.accept(ModBlockTagGenerator.SOLAR_MODIFIERS, holder.get());
            add.accept(NANOBOT_MODIFIERS, holder.get());
        }
    }
}
