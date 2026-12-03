package nadiendev.voidminersremastered.expansion.nanobot;

import com.mojang.serialization.Codec;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBlockItem;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotEffectModifierBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteArmorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteExcavatorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteModuleItem;
import nadiendev.voidminersremastered.init.ModBlockEntities;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.init.ModRarities;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** Every registry entry of the nanobot module. Filled by {@link #init(IEventBus)} from NanobotModule#register. */
public final class NanobotContent {
    private NanobotContent() {}

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, VoidMinersRemastered.MODID);

    public static final String[] ARMOR_PIECES = {"helmet", "chestplate", "leggings", "boots"};

    /** Nanite Spire (area beacon) controllers by tier. */
    public static final Map<String, DeferredBlock<NanobotBeaconBlock>> SPIRES = new LinkedHashMap<>();
    /** Nanite Tether (personal beacon) controllers by tier. */
    public static final Map<String, DeferredBlock<NanobotBeaconBlock>> TETHERS = new LinkedHashMap<>();
    public static final Map<NanobotEffect, DeferredBlock<NanobotEffectModifierBlock>> MODIFIERS = new EnumMap<>(NanobotEffect.class);
    public static final Map<String, DeferredItem<Item>> ARMOR = new LinkedHashMap<>();

    public static DeferredItem<Item> EXCAVATOR;
    public static DeferredItem<Item> CAPACITY_MODULE;
    public static DeferredItem<Item> AREA_MODULE;

    /**
     * In 26.1.2 the armor material is a plain record (not a registry entry). It uses the vanilla netherite
     * equipment asset (worn layer) for now, exactly like the 1.21.1 port used the netherite armor layer.
     */
    public static final ArmorMaterial NANITE_WEAVE = new ArmorMaterial(
            0,
            Util.make(new EnumMap<>(ArmorType.class), map -> {
                map.put(ArmorType.BOOTS, 3);
                map.put(ArmorType.LEGGINGS, 6);
                map.put(ArmorType.CHESTPLATE, 8);
                map.put(ArmorType.HELMET, 3);
                map.put(ArmorType.BODY, 11);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.0f,
            0.1f,
            ItemTags.NETHERITE_TOOL_MATERIALS, // unused: the armor is unbreakable and not repairable
            EquipmentAssets.NETHERITE
    );

    public static DeferredHolder<BlockEntityType<?>, BlockEntityType<NanobotBeaconBE>> BEACON_BE;

    public static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY;
    public static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAPACITY_MODULES;
    public static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AREA_MODULES;

    private static boolean initialized = false;

    public static void init(IEventBus modBus) {
        if (initialized) return;
        initialized = true;

        // ------------------------------------------------ data components
        ENERGY = intComponent("nanite_energy");
        CAPACITY_MODULES = intComponent("nanite_capacity_modules");
        AREA_MODULES = intComponent("nanite_area_modules");

        // ------------------------------------------------ beacons
        for (String tier : VoidMinersRemastered.TIERS) {
            CustomColorUtil color = ModRarities.getColorForCrystal(tier);
            Rarity rarity = rarity(tier);
            SPIRES.put(tier, registerColoredBlock(tier + "_nanite_spire",
                    p -> new NanobotBeaconBlock(p, tier, false, color), NanobotContent::machineProps, rarity, color));
            TETHERS.put(tier, registerColoredBlock(tier + "_nanite_tether",
                    p -> new NanobotBeaconBlock(p, tier, true, color), NanobotContent::machineProps, rarity, color));
            FeatureConfig.bind(SPIRES.get(tier), "nanobot_beacon_area." + tier);
            FeatureConfig.bind(TETHERS.get(tier), "nanobot_beacon_personal." + tier);
        }

        // ------------------------------------------------ effect modifiers
        for (NanobotEffect effect : NanobotEffect.values()) {
            CustomColorUtil color = CustomColorUtil.fromHex(effect.color);
            DeferredBlock<NanobotEffectModifierBlock> holder = registerColoredBlock(effect.blockId(),
                    p -> new NanobotEffectModifierBlock(p, effect, color),
                    () -> BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops(),
                    effect.isSpecial() ? Rarity.EPIC : Rarity.RARE, color);
            MODIFIERS.put(effect, holder);
            FeatureConfig.bind(holder, effect.featureKey());
        }

        // ------------------------------------------------ gear
        ArmorType[] types = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
        for (int i = 0; i < ARMOR_PIECES.length; i++) {
            ArmorType type = types[i];
            DeferredItem<Item> item = ModItems.ITEMS.<Item>registerItem("nanite_weave_" + ARMOR_PIECES[i],
                    p -> new NaniteArmorItem(NANITE_WEAVE, type, p),
                    () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
            ARMOR.put(ARMOR_PIECES[i], item);
            FeatureConfig.bind(item, "nanobot_gear.armor");
        }

        EXCAVATOR = ModItems.ITEMS.<Item>registerItem("nanite_excavator",
                NaniteExcavatorItem::new,
                () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        CAPACITY_MODULE = ModItems.ITEMS.<Item>registerItem("nanite_capacitor_cell",
                p -> new NaniteModuleItem(NaniteModuleItem.Kind.CAPACITY, p),
                () -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
        AREA_MODULE = ModItems.ITEMS.<Item>registerItem("nanite_excavation_lattice",
                p -> new NaniteModuleItem(NaniteModuleItem.Kind.AREA, p),
                () -> new Item.Properties().stacksTo(16).rarity(Rarity.RARE));
        FeatureConfig.bind(EXCAVATOR, "nanobot_gear.excavator");
        FeatureConfig.bind(CAPACITY_MODULE, "nanobot_gear.modules");
        FeatureConfig.bind(AREA_MODULE, "nanobot_gear.modules");

        // ------------------------------------------------ block entities
        BEACON_BE = ModBlockEntities.BLOCK_ENTITIES.register("nanite_beacon",
                () -> new BlockEntityType<>(NanobotBeaconBE::new, allBeaconBlocks()));

        COMPONENTS.register(modBus);
    }

    /**
     * Same as ModBlocks.registerColoredBlock, but the block item is a NanobotBlockItem: it adds the tooltip of the
     * nanobot blocks (Block#appendHoverText no longer exists in 26.1.2 and the core ColoredBlockItem does not know them).
     */
    private static <T extends Block> DeferredBlock<T> registerColoredBlock(String name, Function<BlockBehaviour.Properties, T> factory,
                                                                          Supplier<BlockBehaviour.Properties> properties,
                                                                          Rarity rarity, CustomColorUtil color) {
        DeferredBlock<T> block = ModBlocks.BLOCKS.registerBlock(name, factory, properties);
        ModItems.ITEMS.<BlockItem>registerItem(name,
                p -> new NanobotBlockItem(block.get(), p, color),
                () -> new Item.Properties().useBlockDescriptionPrefix().rarity(rarity));
        return block;
    }

    private static Block[] allBeaconBlocks() {
        List<Block> blocks = new ArrayList<>();
        SPIRES.values().forEach(holder -> blocks.add(holder.get()));
        TETHERS.values().forEach(holder -> blocks.add(holder.get()));
        return blocks.toArray(new Block[0]);
    }

    public static List<Item> gearItems() {
        List<Item> items = new ArrayList<>();
        ARMOR.values().forEach(holder -> items.add(holder.get()));
        items.add(EXCAVATOR.get());
        return items;
    }

    /** True for every block registered by this module (the core model providers skip them: the nanobot providers own them). */
    public static boolean ownsBlock(Block block) {
        return block instanceof NanobotBeaconBlock || block instanceof NanobotEffectModifierBlock;
    }

    /** True for every item registered by this module. */
    public static boolean ownsItem(Item item) {
        return (item instanceof BlockItem blockItem && ownsBlock(blockItem.getBlock()))
                || item instanceof NaniteArmorItem || item instanceof NaniteExcavatorItem || item instanceof NaniteModuleItem;
    }

    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> intComponent(String name) {
        return COMPONENTS.register(name, () -> DataComponentType.<Integer>builder()
                .persistent(Codec.INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT)
                .build());
    }

    private static BlockBehaviour.Properties machineProps() {
        return BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 7);
    }

    private static Rarity rarity(String tier) {
        return switch (tier) {
            case "verdium", "azurine" -> Rarity.UNCOMMON;
            case "caerium", "amethystine" -> Rarity.RARE;
            case "rosarium", "ultimate" -> Rarity.EPIC;
            default -> Rarity.COMMON;
        };
    }
}
