package nadiendev.voidminersremastered.expansion.mining;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.datagen.ModBlockTagGenerator;
import nadiendev.voidminersremastered.expansion.ExpansionModule;
import nadiendev.voidminersremastered.expansion.mining.datagen.MiningLang;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.util.MiscUtil;
import nadiendev.voidminersremastered.world.multiblock.MinerMultiblocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Mining expansion: Void Resourceful Laser (a Void Miner family whose output is chosen by the Stone / Botanic /
 * Mob Drops kind modifiers), Umbraline, Void Resonators (catalysts) and the Yield Oracle (exact output %).
 */
public class MiningModule implements ExpansionModule {
    @Override
    public boolean ownsModels(Identifier id) {
        return BuiltInRegistries.BLOCK.get(id).map(MiningContent::ownsBlock).orElse(false)
                || BuiltInRegistries.ITEM.get(id).map(MiningContent::ownsItem).orElse(false);
    }

    @Override
    public String id() {
        return "mining";
    }

    @Override
    public void declareFeatures() {
        FeatureConfig.declare("resourceful_laser");
        for (String tier : VoidMinersRemastered.TIERS) FeatureConfig.declare("resourceful_laser." + tier);
        FeatureConfig.declare("resourceful_laser.modifier");
        for (MinerKind kind : MinerKind.MODIFIER_KINDS) FeatureConfig.declare(kind.featureRoot);
        FeatureConfig.declare("catalysts");
        for (String id : MiningContent.RESONATOR_IDS) FeatureConfig.declare("catalysts." + id);
        FeatureConfig.declare("umbraline");
        FeatureConfig.declare("yield_oracle");
    }

    @Override
    public void loadConfig() {
        MiningConfig.load();
    }

    @Override
    public void register(IEventBus modBus) {
        MiningContent.register(modBus);
    }

    @Override
    public void commonSetup() {
        // Void Resourceful Laser: same multiblock as the Void Miner of its tier
        List<CrystalSet> sets = CrystalSet.sets();
        for (int i = 0; i < sets.size(); i++) {
            CrystalSet set = sets.get(i);
            MiscUtil.tierMap.put(MinerKind.LASER.structurePath(set.name), i + 1);
            MinerMultiblocks.registerVariant(MinerKind.LASER.structurePath(set.name), set.name, MiningContent.LASERS.get(i).get());
        }
    }

    @Override
    public void addTranslations(String lang, BiConsumer<String, String> add) {
        MiningLang.add(lang, add);
    }

    @Override
    public void addBlockTags(BiConsumer<TagKey<Block>, Block> add) {
        for (Block block : MiningContent.allBlocks()) {
            add.accept(BlockTags.MINEABLE_WITH_PICKAXE, block);
            add.accept(BlockTags.NEEDS_STONE_TOOL, block);
        }
        // kind modifiers fit the modifier slots of every Void Miner pattern
        MiningContent.KIND_MODIFIERS.values().forEach(modifier -> add.accept(ModBlockTagGenerator.MINER_MODIFIERS, modifier.get()));
    }

    @Override
    public void addItemTags(BiConsumer<TagKey<Item>, Item> add) {
        add.accept(itemTag("c", "gems/umbraline"), MiningContent.UMBRALINE_SHARD.get());
        add.accept(itemTag("c", "gems"), MiningContent.UMBRALINE_SHARD.get());
        MiningContent.RESONATORS.values().forEach(resonator -> add.accept(itemTag(VoidMinersRemastered.MODID, "void_resonators"), resonator.get()));
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }
}
