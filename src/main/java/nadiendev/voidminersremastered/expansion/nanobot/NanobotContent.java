package nadiendev.voidminersremastered.expansion.nanobot;

import com.mojang.serialization.Codec;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotEffectModifierBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteArmorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteExcavatorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteModuleItem;
import nadiendev.voidminersremastered.init.ModBlockEntities;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.util.ColorUtil;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every registry entry of the nanobot module. Filled by {@link #init(IEventBus)} from NanobotModule#register. */
public final class NanobotContent {
    private NanobotContent() {}

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, VoidMinersRemastered.MODID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, VoidMinersRemastered.MODID);

    public static final String[] ARMOR_PIECES = {"helmet", "chestplate", "leggings", "boots"};

    /** Nanite Spire (area beacon) controllers by tier. */
    public static final Map<String, DeferredHolder<Block, NanobotBeaconBlock>> SPIRES = new LinkedHashMap<>();
    /** Nanite Tether (personal beacon) controllers by tier. */
    public static final Map<String, DeferredHolder<Block, NanobotBeaconBlock>> TETHERS = new LinkedHashMap<>();
    public static final Map<NanobotEffect, DeferredHolder<Block, NanobotEffectModifierBlock>> MODIFIERS = new EnumMap<>(NanobotEffect.class);
    public static final Map<String, DeferredItem<Item>> ARMOR = new LinkedHashMap<>();


    public static DeferredItem<Item> EXCAVATOR;
    public static DeferredItem<Item> CAPACITY_MODULE;
    public static DeferredItem<Item> AREA_MODULE;

    public static DeferredHolder<ArmorMaterial, ArmorMaterial> NANITE_WEAVE;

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

        // ------------------------------------------------ armor material (uses the vanilla netherite armor layer for now)
        NANITE_WEAVE = ARMOR_MATERIALS.register("nanite_weave", () -> new ArmorMaterial(
                Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                    map.put(ArmorItem.Type.BOOTS, 3);
                    map.put(ArmorItem.Type.LEGGINGS, 6);
                    map.put(ArmorItem.Type.CHESTPLATE, 8);
                    map.put(ArmorItem.Type.HELMET, 3);
                    map.put(ArmorItem.Type.BODY, 11);
                }),
                15,
                SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("netherite"))),
                3.0f,
                0.1f
        ));

        // ------------------------------------------------ beacons
        for (String tier : VoidMinersRemastered.TIERS) {
            ColorUtil color = ColorUtil.getColorForCrystal(tier);
            Rarity rarity = rarity(tier);
            SPIRES.put(tier, ModBlocks.registerColoredBlock(tier + "_nanite_spire",
                    () -> new NanobotBeaconBlock(machineProps(), tier, false, color), rarity, color));
            TETHERS.put(tier, ModBlocks.registerColoredBlock(tier + "_nanite_tether",
                    () -> new NanobotBeaconBlock(machineProps(), tier, true, color), rarity, color));
            FeatureConfig.bind(SPIRES.get(tier), "nanobot_beacon_area." + tier);
            FeatureConfig.bind(TETHERS.get(tier), "nanobot_beacon_personal." + tier);
        }

        // ------------------------------------------------ effect modifiers
        for (NanobotEffect effect : NanobotEffect.values()) {
            ColorUtil color = ColorUtil.fromHex(effect.color);
            DeferredHolder<Block, NanobotEffectModifierBlock> holder = ModBlocks.registerColoredBlock(effect.blockId(),
                    () -> new NanobotEffectModifierBlock(BlockBehaviour.Properties.of().strength(5, 6).requiresCorrectToolForDrops(), effect, color),
                    effect.isSpecial() ? Rarity.EPIC : Rarity.RARE, color);
            MODIFIERS.put(effect, holder);
            FeatureConfig.bind(holder, effect.featureKey());
        }


        // ------------------------------------------------ gear
        ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        for (int i = 0; i < ARMOR_PIECES.length; i++) {
            ArmorItem.Type type = types[i];
            DeferredItem<Item> item = ModItems.ITEMS.register("nanite_weave_" + ARMOR_PIECES[i],
                    () -> new NaniteArmorItem(NANITE_WEAVE, type, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
            ARMOR.put(ARMOR_PIECES[i], item);
            FeatureConfig.bind(item, "nanobot_gear.armor");
        }

        EXCAVATOR = ModItems.ITEMS.register("nanite_excavator",
                () -> new NaniteExcavatorItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
        CAPACITY_MODULE = ModItems.ITEMS.register("nanite_capacitor_cell",
                () -> new NaniteModuleItem(NaniteModuleItem.Kind.CAPACITY, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
        AREA_MODULE = ModItems.ITEMS.register("nanite_excavation_lattice",
                () -> new NaniteModuleItem(NaniteModuleItem.Kind.AREA, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
        FeatureConfig.bind(EXCAVATOR, "nanobot_gear.excavator");
        FeatureConfig.bind(CAPACITY_MODULE, "nanobot_gear.modules");
        FeatureConfig.bind(AREA_MODULE, "nanobot_gear.modules");

        // ------------------------------------------------ block entities
        BEACON_BE = ModBlockEntities.BLOCK_ENTITIES.register("nanite_beacon",
                () -> BlockEntityType.Builder.of(NanobotBeaconBE::new, allBeaconBlocks()).build(null));

        ARMOR_MATERIALS.register(modBus);
        COMPONENTS.register(modBus);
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
