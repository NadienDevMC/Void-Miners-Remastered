package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.common.condition.FeatureEnabledCondition;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Crafting recipes of the mining module. Every recipe is behind voidminersremastered:feature_enabled conditions.
 * Existing recipes are not touched; the Umbraline modifier recipes are NEW alternative recipes with their own ids.
 */
public class MiningRecipeProvider extends RecipeProvider {
    protected MiningRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    private RecipeOutput when(String... features) {
        ICondition[] conditions = new ICondition[features.length];
        for (int i = 0; i < features.length; i++) conditions[i] = new FeatureEnabledCondition(features[i]);
        return this.output.withConditions(conditions);
    }

    private static ResourceKey<Recipe<?>> recipeKey(String path) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path));
    }

    @Override
    protected void buildRecipes() {
        List<CrystalSet> sets = CrystalSet.sets();
        Item umbraline = MiningContent.UMBRALINE_SHARD.get();

        // ---- Umbraline: alternative modifier recipes (x2 output), the originals stay
        for (int i = 0; i < sets.size(); i++) {
            CrystalSet set = sets.get(i);
            if (set.CRYSTAL == null) continue;
            modifierVariant(set, set.SPEED_MOD.get(), i > 0 ? sets.get(i - 1).SPEED_MOD.get() : ModBlocks.NULL_MOD.get(), umbraline);
            modifierVariant(set, set.ENERGY_MOD.get(), i > 0 ? sets.get(i - 1).ENERGY_MOD.get() : ModBlocks.NULL_MOD.get(), umbraline);
            modifierVariant(set, set.ITEM_MOD.get(), i > 0 ? sets.get(i - 1).ITEM_MOD.get() : ModBlocks.NULL_MOD.get(), umbraline);
        }

        // ---- Kind modifiers. The Stone Modifier needs no Umbraline: Umbraline only comes out of a laser with it.
        this.shaped(RecipeCategory.MISC, MiningContent.KIND_MODIFIERS.get(MinerKind.RESOURCE).get())
                .pattern("CPC").pattern("POP").pattern("CPC")
                .define('C', Blocks.COBBLESTONE)
                .define('P', Items.IRON_PICKAXE)
                .define('O', Blocks.OBSIDIAN)
                .unlockedBy("has_obsidian", this.has(Blocks.OBSIDIAN))
                .save(when(MinerKind.RESOURCE.featureRoot));
        this.shaped(RecipeCategory.MISC, MiningContent.KIND_MODIFIERS.get(MinerKind.BOTANIC).get())
                .pattern("USU").pattern("SMS").pattern("USU")
                .define('U', umbraline)
                .define('S', Items.OAK_SAPLING)
                .define('M', Blocks.MOSS_BLOCK)
                .unlockedBy("has_umbraline", this.has(umbraline))
                .save(when(MinerKind.BOTANIC.featureRoot, "umbraline"));
        this.shaped(RecipeCategory.MISC, MiningContent.KIND_MODIFIERS.get(MinerKind.MOB).get())
                .pattern("UBU").pattern("BEB").pattern("UBU")
                .define('U', umbraline)
                .define('B', Items.BONE)
                .define('E', Items.ENDER_PEARL)
                .unlockedBy("has_umbraline", this.has(umbraline))
                .save(when(MinerKind.MOB.featureRoot, "umbraline"));

        // ---- Void Resourceful Laser controllers: from the Void Miner of the same tier
        for (int i = 0; i < sets.size(); i++) {
            CrystalSet set = sets.get(i);
            Item controller = MiningContent.LASERS.get(i).get().asItem();
            ItemLike tool = i == 0 ? Items.IRON_PICKAXE : i < 5 ? Items.DIAMOND_PICKAXE : Items.NETHERITE_PICKAXE;
            ShapedRecipeBuilder builder = this.shaped(RecipeCategory.MISC, controller)
                    .define('B', set.CRYSTAL_BLOCK.get())
                    .define('O', Blocks.OBSIDIAN)
                    .define('T', tool)
                    .define('G', Items.GLASS)
                    .define('C', set.CONTROLLER.get())
                    .unlockedBy("has_block", this.has(set.CRYSTAL_BLOCK.get()));
            if (i == 0) {
                // first tier: no Umbraline (it only comes out of a laser with a Stone Modifier)
                builder.pattern("GTG").pattern("GCG").pattern("BOB")
                        .save(when(MinerKind.LASER.featureKey(set.name)));
            } else {
                builder.pattern("UTU").pattern("GCG").pattern("BOB")
                        .define('U', umbraline)
                        .save(when(MinerKind.LASER.featureKey(set.name), "umbraline"));
            }
        }

        // ---- Void Resonators (vanilla items + Umbraline)
        resonator("diamond_resonator", 2, "UDU", "DRD", "UDU", Items.DIAMOND, Items.REDSTONE_BLOCK, umbraline);
        resonator("emerald_resonator", 2, "UDU", "DRD", "UDU", Items.EMERALD, Items.REDSTONE_BLOCK, umbraline);
        resonator("debris_resonator", 2, "UDU", "DRD", "UDU", Items.NETHERITE_SCRAP, Items.REDSTONE_BLOCK, umbraline);
        resonator("umbraline_resonator", 4, "UUU", "UDU", "URU", CrystalSet.AMETHYSTINE.CRYSTAL.get(), Items.REDSTONE_BLOCK, umbraline);
        resonator("star_resonator", 1, "DUD", "URU", "DUD", Items.NETHERITE_INGOT, Items.NETHER_STAR, umbraline);

        // ---- Yield Oracle
        this.shaped(RecipeCategory.TOOLS, MiningContent.YIELD_ORACLE.get())
                .pattern(" P ").pattern("PCP").pattern(" R ")
                .define('P', ModBlocks.GLASS_PANEL.get())
                .define('C', Items.COMPASS)
                .define('R', CrystalSet.RUBETINE.CRYSTAL.get())
                .unlockedBy("has_compass", this.has(Items.COMPASS))
                .save(when("yield_oracle"));
    }

    private void modifierVariant(CrystalSet set, ItemLike result, ItemLike previous, Item umbraline) {
        String path = BuiltInRegistries.ITEM.getKey(result.asItem()).getPath();
        this.shaped(RecipeCategory.MISC, result, 2)
                .pattern("CUC").pattern("UMU").pattern("CUC")
                .define('C', set.CRYSTAL.get())
                .define('U', umbraline)
                .define('M', previous)
                .unlockedBy("has_umbraline", this.has(umbraline))
                .save(when("umbraline", "void_miner." + set.name), recipeKey("umbraline/" + path));
    }

    private void resonator(String resonatorId, int count, String row1, String row2, String row3,
                           ItemLike side, ItemLike bottom, Item umbraline) {
        this.shaped(RecipeCategory.MISC, MiningContent.RESONATORS.get(resonatorId).get(), count)
                .pattern(row1).pattern(row2).pattern(row3)
                .define('U', umbraline)
                .define('D', side)
                .define('R', bottom)
                .unlockedBy("has_umbraline", this.has(umbraline))
                .save(when("catalysts." + resonatorId, "umbraline"));
    }

    /**
     * 26.1.2: {@link RecipeProvider} no longer implements {@code DataProvider}; the {@code Runner} is what is
     * registered. Its name must differ from the core runner or datagen fails.
     */
    public static final class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new MiningRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Void Miners mining expansion recipes";
        }
    }
}
