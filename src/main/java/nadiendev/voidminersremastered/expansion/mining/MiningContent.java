package nadiendev.voidminersremastered.expansion.mining;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.augment.ResonatorItem;
import nadiendev.voidminersremastered.expansion.mining.laser.KindModifierBlock;
import nadiendev.voidminersremastered.expansion.mining.laser.VoidResourcefulLaserBE;
import nadiendev.voidminersremastered.expansion.mining.laser.VoidResourcefulLaserBlock;
import nadiendev.voidminersremastered.expansion.mining.yield.YieldOracleItem;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlockEntities;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.init.ModRarities;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.item.ColoredItem;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything the mining module registers. Filled by {@link #register(IEventBus)} (after CrystalSet.initSets). */
public final class MiningContent {
    private MiningContent() {}

    public static final CustomColorUtil UMBRALINE_COLOR = CustomColorUtil.fromHex("#7B4FB8");

    public static final List<String> RESONATOR_IDS = List.of(
            "diamond_resonator", "emerald_resonator", "debris_resonator", "umbraline_resonator", "star_resonator");

    private static final Rarity[] TIER_RARITY = {
            Rarity.COMMON, Rarity.COMMON, Rarity.COMMON, Rarity.UNCOMMON, Rarity.UNCOMMON,
            Rarity.RARE, Rarity.RARE, Rarity.EPIC, Rarity.EPIC
    };

    /** Void Resourceful Laser controllers, one per tier (CrystalSet order). */
    public static final List<DeferredHolder<Block, VoidResourcefulLaserBlock>> LASERS = new ArrayList<>();
    /** Kind modifiers by recipe kind (RESOURCE = Stone, BOTANIC = Botanic, MOB = Mob Drops). */
    public static final Map<MinerKind, DeferredHolder<Block, KindModifierBlock>> KIND_MODIFIERS = new EnumMap<>(MinerKind.class);
    public static final Map<String, DeferredItem<ResonatorItem>> RESONATORS = new LinkedHashMap<>();

    public static DeferredItem<Item> UMBRALINE_SHARD;
    public static DeferredItem<YieldOracleItem> YIELD_ORACLE;

    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<VoidResourcefulLaserBE>> LASER_BE;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path);
    }

    private static BlockBehaviour.Properties machineProperties() {
        return BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops().noOcclusion();
    }

    public static void register(IEventBus modBus) {
        List<CrystalSet> sets = CrystalSet.sets();

        // ---- Void Resourceful Laser controllers (9 tiers)
        for (int i = 0; i < sets.size(); i++) {
            CrystalSet set = sets.get(i);
            Identifier structure = id(MinerKind.LASER.structurePath(set.name));
            DeferredHolder<Block, VoidResourcefulLaserBlock> holder = ModBlocks.registerColoredBlock(MinerKind.LASER.blockId(set.name),
                    p -> new VoidResourcefulLaserBlock(p, structure, set.name, set.color),
                    MiningContent::machineProperties,
                    TIER_RARITY[i], set.color);
            FeatureConfig.bind(holder, MinerKind.LASER.featureKey(set.name));
            LASERS.add(holder);
        }

        // ---- Kind modifiers (single, not tiered)
        for (MinerKind kind : MinerKind.MODIFIER_KINDS) {
            CustomColorUtil color = switch (kind) {
                case RESOURCE -> ModRarities.AURANTIUM_COLOR;
                case BOTANIC -> ModRarities.VERDIUM_COLOR;
                default -> ModRarities.RUBETINE_COLOR;
            };
            DeferredHolder<Block, KindModifierBlock> holder = ModBlocks.registerColoredBlock(kind.modifierId,
                    p -> new KindModifierBlock(p, color, kind),
                    () -> BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops(),
                    Rarity.UNCOMMON, color);
            FeatureConfig.bind(holder, kind.featureRoot);
            KIND_MODIFIERS.put(kind, holder);
        }

        // ---- Items
        UMBRALINE_SHARD = ModItems.ITEMS.<Item>registerItem("umbraline_shard",
                p -> new ColoredItem(p, UMBRALINE_COLOR),
                () -> new Item.Properties().rarity(Rarity.UNCOMMON));
        FeatureConfig.bind(UMBRALINE_SHARD, "umbraline");

        YIELD_ORACLE = ModItems.ITEMS.registerItem("yield_oracle",
                YieldOracleItem::new,
                () -> new Item.Properties().stacksTo(1));
        FeatureConfig.bind(YIELD_ORACLE, "yield_oracle");

        for (String resonatorId : RESONATOR_IDS) {
            Rarity rarity = resonatorId.equals("star_resonator") ? Rarity.EPIC : Rarity.RARE;
            DeferredItem<ResonatorItem> item = ModItems.ITEMS.registerItem(resonatorId,
                    p -> new ResonatorItem(p, resonatorId),
                    () -> new Item.Properties().rarity(rarity));
            FeatureConfig.bind(item, "catalysts." + resonatorId);
            RESONATORS.put(resonatorId, item);
        }

        // ---- Block entity
        LASER_BE = ModBlockEntities.BLOCK_ENTITIES.register("void_resourceful_laser", () ->
                new BlockEntityType<>(VoidResourcefulLaserBE::new, LASERS.stream().map(DeferredHolder::get).toArray(Block[]::new)));
    }

    /** Every new block (for tags / models). */
    public static List<Block> allBlocks() {
        List<Block> blocks = new ArrayList<>();
        LASERS.forEach(holder -> blocks.add(holder.get()));
        KIND_MODIFIERS.values().forEach(holder -> blocks.add(holder.get()));
        return blocks;
    }

    /** True if the block belongs to the mining module (the core model providers skip it, MiningModelProvider owns it). */
    public static boolean ownsBlock(Holder<Block> holder) {
        return allBlocks().contains(holder.value());
    }

    /** True if the item belongs to the mining module (block items of its blocks and its plain items). */
    public static boolean ownsItem(Holder<Item> holder) {
        Item item = holder.value();
        if (item == UMBRALINE_SHARD.get() || item == YIELD_ORACLE.get()) return true;
        for (DeferredItem<ResonatorItem> resonator : RESONATORS.values()) {
            if (item == resonator.get()) return true;
        }
        return allBlocks().stream().anyMatch(block -> block.asItem() == item);
    }
}
