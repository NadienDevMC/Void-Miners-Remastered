package nadiendev.voidminersremastered.expansion;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;

import java.util.function.BiConsumer;

/**
 * One group of new content. The main mod class and the shared datagen providers call these hooks,
 * so each module only edits files inside its own package.
 * <p>
 * Order at startup: declareFeatures -> (FeatureConfig.load) -> loadConfig -> register.
 * Later: commonSetup (inside enqueueWork). On /reload: loadConfig again.
 */
public interface ExpansionModule {
    /** Short id, e.g. "energy". */
    String id();

    /** Declare every on/off switch of this module with FeatureConfig.declare(...). */
    default void declareFeatures() {}

    /** Load this module's own json5 config (called at startup and on /reload). */
    default void loadConfig() {}

    /** Register content. Use ModBlocks/ModItems/ModBlockEntities registers or own DeferredRegisters on modBus. */
    default void register(IEventBus modBus) {}

    /** Runs inside FMLCommonSetupEvent#enqueueWork (multiblock patterns, etc.). */
    default void commonSetup() {}

    /** lang is "en" (en_us, also used by ja/zh/ru as fallback) or "es" (es_es, es_ar, es_cl, es_mx). */
    default void addTranslations(String lang, BiConsumer<String, String> add) {}

    default void addBlockTags(BiConsumer<TagKey<Block>, Block> add) {}

    default void addItemTags(BiConsumer<TagKey<Item>, Item> add) {}

    /**
     * True when this module generates the block state / models / item model of this block or item itself (its own
     * datagen providers), so the core model providers leave it out of their known blocks/items.
     */
    default boolean ownsModels(Identifier id) {
        return false;
    }
}
