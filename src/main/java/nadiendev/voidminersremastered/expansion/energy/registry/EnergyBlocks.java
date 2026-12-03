package nadiendev.voidminersremastered.expansion.energy.registry;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyControllerBlock;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyPartBlock;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.block.TempestModifierBlock;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyBlockItem;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.init.ModRarities;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** Every block of the energy module. Class-loaded from EnergyModule#register via {@link #init()}. */
public final class EnergyBlocks {
    private EnergyBlocks() {}

    public static final Map<MachineKind, Map<String, DeferredHolder<Block, EnergyControllerBlock>>> CONTROLLERS = new EnumMap<>(MachineKind.class);
    public static final Map<String, DeferredHolder<Block, TempestModifierBlock>> RAINFALL_CONDENSERS = new LinkedHashMap<>();
    public static final Map<String, DeferredHolder<Block, TempestModifierBlock>> ION_SIPHONS = new LinkedHashMap<>();
    public static final Map<CoolingBlock.Grade, DeferredHolder<Block, CoolingBlock>> COOLANT_VENTS = new EnumMap<>(CoolingBlock.Grade.class);

    /** Generic (non tiered) parts, with the feature key of their machine. */
    public static final DeferredHolder<Block, EnergyPartBlock> STORM_CONDUIT = part("storm_conduit", "#C9A227", "tempest_collector");
    public static final DeferredHolder<Block, EnergyPartBlock> STORM_SPIRE = part("storm_spire", "#FFE45C", "tempest_collector");
    public static final DeferredHolder<Block, EnergyPartBlock> VOID_CELL = part("void_cell", "#5C6BFF", "void_reservoir");

    static {
        for (MachineKind kind : MachineKind.values()) {
            Map<String, DeferredHolder<Block, EnergyControllerBlock>> byTier = new LinkedHashMap<>();
            for (String tier : VoidMinersRemastered.TIERS) {
                CustomColorUtil color = ModRarities.getColorForCrystal(tier);
                byTier.put(tier, register(kind.blockId(tier),
                        p -> new EnergyControllerBlock(p, kind, tier), () -> machineProps().noOcclusion(),
                        EnergyUtil.rarity(tier), color));
            }
            CONTROLLERS.put(kind, byTier);
        }

        for (String tier : VoidMinersRemastered.TIERS) {
            CustomColorUtil color = ModRarities.getColorForCrystal(tier);
            for (TempestModifierBlock.Type type : TempestModifierBlock.Type.values()) {
                DeferredHolder<Block, TempestModifierBlock> holder = register(tier + "_" + type.suffix,
                        p -> new TempestModifierBlock(p, tier, type), EnergyBlocks::machineProps,
                        EnergyUtil.rarity(tier), color);
                (type == TempestModifierBlock.Type.RAINFALL ? RAINFALL_CONDENSERS : ION_SIPHONS).put(tier, holder);
            }
        }

        for (CoolingBlock.Grade grade : CoolingBlock.Grade.values()) {
            CustomColorUtil color = CustomColorUtil.fromHex(grade.color);
            COOLANT_VENTS.put(grade, register(grade.blockId(),
                    p -> new CoolingBlock(p, grade), () -> BlockBehaviour.Properties.of()
                            .strength(3.5f, 6)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops(),
                    grade.ordinal() >= 2 ? Rarity.RARE : Rarity.UNCOMMON, color));
        }
    }

    private static BlockBehaviour.Properties machineProps() {
        return BlockBehaviour.Properties.of()
                .strength(5, 6)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private static DeferredHolder<Block, EnergyPartBlock> part(String id, String hex, String featureKey) {
        CustomColorUtil color = CustomColorUtil.fromHex(hex);
        return register(id,
                p -> new EnergyPartBlock(p, color, featureKey, "tooltip.voidminersremastered.energy.part." + id), EnergyBlocks::machineProps,
                Rarity.UNCOMMON, color);
    }

    /** Registers a block plus its EnergyBlockItem (coloured name + block tooltip), like ModBlocks#registerColoredBlock. */
    private static <T extends Block> DeferredBlock<T> register(String name, Function<BlockBehaviour.Properties, T> factory,
                                                               Supplier<BlockBehaviour.Properties> properties,
                                                               Rarity rarity, CustomColorUtil color) {
        DeferredBlock<T> block = ModBlocks.BLOCKS.registerBlock(name, factory, properties);
        ModItems.ITEMS.<Item>registerItem(name,
                p -> new EnergyBlockItem(block.get(), p, color),
                () -> new Item.Properties().useBlockDescriptionPrefix().rarity(rarity));
        return block;
    }

    public static DeferredHolder<Block, EnergyControllerBlock> controller(MachineKind kind, String tier) {
        return CONTROLLERS.get(kind).get(tier);
    }

    public static Block[] controllerBlocks(MachineKind kind) {
        return CONTROLLERS.get(kind).values().stream().map(DeferredHolder::get).toArray(Block[]::new);
    }

    /** Every block of the module (for tags). */
    public static List<DeferredHolder<Block, ? extends Block>> all() {
        List<DeferredHolder<Block, ? extends Block>> all = new ArrayList<>();
        CONTROLLERS.values().forEach(map -> all.addAll(map.values()));
        all.addAll(RAINFALL_CONDENSERS.values());
        all.addAll(ION_SIPHONS.values());
        all.addAll(COOLANT_VENTS.values());
        all.add(STORM_CONDUIT);
        all.add(STORM_SPIRE);
        all.add(VOID_CELL);
        return all;
    }

    /** Links every block to its on/off switch. */
    public static void bindFeatures() {
        CONTROLLERS.forEach((kind, map) -> map.forEach((tier, holder) -> FeatureConfig.bind(holder, kind.featureKey(tier))));
        RAINFALL_CONDENSERS.forEach((tier, holder) -> FeatureConfig.bind(holder, MachineKind.TEMPEST_COLLECTOR.featureKey(tier)));
        ION_SIPHONS.forEach((tier, holder) -> FeatureConfig.bind(holder, MachineKind.TEMPEST_COLLECTOR.featureKey(tier)));
        COOLANT_VENTS.forEach((grade, holder) -> FeatureConfig.bind(holder, grade.featureKey()));
        FeatureConfig.bind(STORM_CONDUIT, MachineKind.TEMPEST_COLLECTOR.id);
        FeatureConfig.bind(STORM_SPIRE, MachineKind.TEMPEST_COLLECTOR.id);
        FeatureConfig.bind(VOID_CELL, MachineKind.VOID_RESERVOIR.id);
    }

    public static void init() {}
}
