package nadiendev.voidminersremastered.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.common.condition.FeatureEnabledCondition;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.init.SolarSet;
import nadiendev.voidminersremastered.server.recipe.MinerRecipe;
import nadiendev.voidminersremastered.server.recipe.WeightedStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {
    public static final ResourceKey<Level> MINING = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("allthemodium", "mining"));

    private static final float GEM_WEIGHT_OVERWORLD = 16f;
    private static final float GEM_WEIGHT_NETHER = 12f;
    private static final float GEM_WEIGHT_MINING = 16f;

    protected ModRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    /** Recipes of a disabled feature (voidminers-features.json5) are not loaded. */
    private static RecipeOutput feature(RecipeOutput output, String key) {
        return output.withConditions(new FeatureEnabledCondition(key));
    }

    @Override
    protected void buildRecipes() {

        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.STRUCTURE_BUILDER,
                        1
                )
                .pattern(" P ")
                .pattern("S  ")
                .pattern("   ")
                .define('P', ModBlocks.STRUCTURE_PANEL.get())
                .define('S', Items.STICK)
                .unlockedBy("hasItem", this.has(ModBlocks.STRUCTURE_PANEL.get()))
                .save(feature(this.output, "structure_builder"));

        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.STRUCTURE_DECONSTRUCTOR.get(),
                        1
                )
                .pattern("IRI")
                .pattern("RPR")
                .pattern("I I")
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('P', ModBlocks.STRUCTURE_PANEL.get())
                .unlockedBy("hasItem", this.has(ModBlocks.STRUCTURE_PANEL.get()))
                .save(feature(this.output, "structure_deconstructor"));

        this.shaped(
                        RecipeCategory.MISC,
                        ModBlocks.STRUCTURE_PANEL.get(),
                        1
                )
                .pattern("IGI")
                .pattern("GRG")
                .pattern("IGI")
                .define('R', Items.REDSTONE)
                .define('G', Items.GOLD_NUGGET)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("hasItem", this.has(Items.IRON_INGOT))
                .save(this.output);

        this.shaped(
                        RecipeCategory.MISC,
                        ModBlocks.FRAME_BASE.get(),
                        1
                )
                .pattern("GIG")
                .pattern("ISI")
                .pattern("GIG")
                .define('S', ModBlocks.STRUCTURE_PANEL.get())
                .define('G', Items.GOLD_NUGGET)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("hasItem", this.has(Items.IRON_INGOT))
                .save(this.output);

        this.shaped(
                        RecipeCategory.MISC,
                        ModBlocks.NULL_MOD.get(),
                        1
                )
                .pattern("OIO")
                .pattern("IGI")
                .pattern("OIO")
                .define('O', Blocks.OBSIDIAN)
                .define('G', ModBlocks.STRUCTURE_PANEL.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("hasItem", this.has(Items.IRON_INGOT))
                .save(this.output);

        this.shapeless(
                        RecipeCategory.MISC,
                        ModBlocks.GLASS_PANEL.get(),
                        1
                )
                .requires(ModBlocks.STRUCTURE_PANEL.get())
                .requires(Items.GLASS)
                .unlockedBy("hasItem", this.has(ModBlocks.STRUCTURE_PANEL.get()))
                .save(this.output);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.RUBETINE.CRYSTAL.get(),
                        4
                )
                .pattern("RBR")
                .pattern("BDB")
                .pattern("RBR")
                .define('R', Items.REDSTONE)
                .define('B', Items.BLAZE_POWDER)
                .define('D', Items.DIAMOND)
                .unlockedBy("hasItem", this.has(Items.DIAMOND))
                .save(this.output);

        List<CrystalSet> allSets = CrystalSet.sets();
        for (int i = 0; i < allSets.size(); i++) {
            CrystalSet set = allSets.get(i);

            // Skip sets without crystals (like ultimate set)
            if (set.CRYSTAL == null) {
                continue;
            }

            RecipeOutput minerOut = feature(this.output, "void_miner." + set.name);

            this.shaped(
                            RecipeCategory.MISC,
                            set.CONTROLLER.get(),
                            1
                    )
                    .pattern("GGG")
                    .pattern("GCG")
                    .pattern("BOB")
                    .define('G', Items.GLASS)
                    .define('B', set.CRYSTAL_BLOCK.get())
                    .define('O', Blocks.OBSIDIAN)
                    .define('C', i > 0 ? allSets.get(i - 1).CONTROLLER.get() : Items.DIAMOND)
                    .unlockedBy("hasItem", this.has(set.CRYSTAL_BLOCK.get()))
                    .save(minerOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.SPEED_MOD.get(),
                            1
                    )
                    .pattern("CcC")
                    .pattern("cMc")
                    .pattern("CcC")
                    .define('C', set.CRYSTAL.get())
                    .define('c', Items.SUGAR)
                    .define('M', i > 0 ? allSets.get(i - 1).SPEED_MOD.get() : ModBlocks.NULL_MOD.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.NULL_MOD.get()))
                    .save(minerOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.FRAME.get(),
                            1
                    )
                    .pattern("COC")
                    .pattern("OFO")
                    .pattern("COC")
                    .define('C', set.CRYSTAL.get())
                    .define('O', Blocks.OBSIDIAN)
                    .define('F', i > 0 ? allSets.get(i - 1).FRAME.get() : ModBlocks.FRAME_BASE.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.FRAME_BASE.get()))
                    .save(minerOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.ENERGY_MOD.get(),
                            1
                    )
                    .pattern("CcC")
                    .pattern("cMc")
                    .pattern("CcC")
                    .define('C', set.CRYSTAL.get())
                    .define('c', Items.REDSTONE)
                    .define('M', i > 0 ? allSets.get(i - 1).ENERGY_MOD.get() : ModBlocks.NULL_MOD.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.NULL_MOD.get()))
                    .save(minerOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.ITEM_MOD.get(),
                            1
                    )
                    .pattern("CcC")
                    .pattern("cMc")
                    .pattern("CcC")
                    .define('C', set.CRYSTAL.get())
                    .define('c', Items.DIAMOND)
                    .define('M', i > 0 ? allSets.get(i - 1).ITEM_MOD.get() : ModBlocks.NULL_MOD.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.NULL_MOD.get()))
                    .save(minerOut);

            this.shapeless(
                            RecipeCategory.MISC,
                            set.CRYSTAL_BLOCK.get(),
                            1
                    )
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .unlockedBy("hasItem", this.has(set.CRYSTAL.get()))
                    .save(this.output);

            this.shapeless(
                            RecipeCategory.MISC,
                            set.CRYSTAL.get(),
                            9
                    )
                    .requires(set.CRYSTAL_BLOCK.get())
                    .unlockedBy("hasItem", this.has(set.CRYSTAL_BLOCK.get()))
                    .save(this.output, recipeKey(set.name + "_crystal_from_block"));
        }

        RecipeOutput ultimateMinerOut = feature(this.output, "void_miner.ultimate");
        // Custom ultimate recipes (no standalone crystal item available)
        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.CONTROLLER.get(),
                        1
                )
                .pattern("GGG")
                .pattern("GCG")
                .pattern("BOB")
                .define('G', Items.GLASS)
                .define('B', CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('O', Blocks.OBSIDIAN)
                .define('C', CrystalSet.ROSARIUM.CONTROLLER.get())
                .unlockedBy("hasItem", this.has(CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get()))
                .save(ultimateMinerOut);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get(),
                        1
                )
                .pattern("RRR")
                .pattern("RNR")
                .pattern("RRR")
                .define('R', CrystalSet.ROSARIUM.CRYSTAL_BLOCK.get())
                .define('N', Items.NETHER_STAR)
                .unlockedBy("hasItem", this.has(CrystalSet.ROSARIUM.CRYSTAL_BLOCK.get()))
                .save(this.output);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.FRAME.get(),
                        1
                )
                .pattern("BOB")
                .pattern("OFO")
                .pattern("BNB")
                .define('B', CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('O', Blocks.OBSIDIAN)
                .define('N', Items.NETHER_STAR)
                .define('F', CrystalSet.ROSARIUM.FRAME.get())
                .unlockedBy("hasItem", this.has(CrystalSet.ROSARIUM.FRAME.get()))
                .save(ultimateMinerOut);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.SPEED_MOD.get(),
                        1
                )
                .pattern("CcC")
                .pattern("cMc")
                .pattern("CcC")
                .define('C', CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('c', Items.SUGAR)
                .define('M', CrystalSet.ROSARIUM.SPEED_MOD.get())
                .unlockedBy("hasItem", this.has(CrystalSet.ROSARIUM.SPEED_MOD.get()))
                .save(ultimateMinerOut);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.ENERGY_MOD.get(),
                        1
                )
                .pattern("CcC")
                .pattern("cMc")
                .pattern("CcC")
                .define('C', CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('c', Items.REDSTONE)
                .define('M', CrystalSet.ROSARIUM.ENERGY_MOD.get())
                .unlockedBy("hasItem", this.has(CrystalSet.ROSARIUM.ENERGY_MOD.get()))
                .save(ultimateMinerOut);

        this.shaped(
                        RecipeCategory.MISC,
                        CrystalSet.ULTIMATE.ITEM_MOD.get(),
                        1
                )
                .pattern("CcC")
                .pattern("cMc")
                .pattern("CcC")
                .define('C', CrystalSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('c', Items.DIAMOND)
                .define('M', CrystalSet.ROSARIUM.ITEM_MOD.get())
                .unlockedBy("hasItem", this.has(CrystalSet.ROSARIUM.ITEM_MOD.get()))
                .save(ultimateMinerOut);

        List<SolarSet> allSolarSets = SolarSet.sets();
        for (int i = 0; i < allSolarSets.size(); i++) {
            SolarSet set = allSolarSets.get(i);

            // Skip sets without crystals (like ultimate set)
            if (set.CRYSTAL == null) {
                continue;
            }

            RecipeOutput solarOut = feature(this.output, "solar_panel." + set.name);

            this.shaped(
                            RecipeCategory.MISC,
                            set.CONTROLLER.get(),
                            1
                    )
                    .pattern("GGG")
                    .pattern("GCG")
                    .pattern("BOB")
                    .define('G', ModBlocks.GLASS_PANEL.get())
                    .define('B', set.CRYSTAL_BLOCK.get())
                    .define('O', Items.DAYLIGHT_DETECTOR)
                    .define('C', i > 0 ? allSolarSets.get(i - 1).CONTROLLER.get() : Items.REDSTONE_BLOCK)
                    .unlockedBy("hasItem", this.has(set.CRYSTAL_BLOCK.get()))
                    .save(solarOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.CRYSTAL.get(),
                            4
                    )
                    .pattern("CcC")
                    .pattern("cPc")
                    .pattern("CcC")
                    .define('C', CrystalSet.sets().get(i).CRYSTAL.get())
                    .define('c', Items.GLOWSTONE_DUST)
                    .define('P', i > 0 ? allSolarSets.get(i - 1).CRYSTAL.get() : Items.REDSTONE)
                    .unlockedBy("hasItem", this.has(i > 0 ? allSolarSets.get(i - 1).CRYSTAL.get() : Items.REDSTONE))
                    .save(solarOut);

            this.shaped(
                            RecipeCategory.MISC,
                            set.FRAME.get(),
                            1
                    )
                    .pattern("IGI")
                    .pattern("GFG")
                    .pattern("IGI")
                    .define('I', set.CRYSTAL.get())
                    .define('G', Items.GOLD_INGOT)
                    .define('F', i > 0 ? allSolarSets.get(i - 1).FRAME.get() : ModBlocks.FRAME_BASE.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.FRAME_BASE.get()))
                    .save(solarOut);

            this.shapeless(
                            RecipeCategory.MISC,
                            set.CRYSTAL_BLOCK.get(),
                            1
                    )
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .requires(set.CRYSTAL.get())
                    .unlockedBy("hasItem", this.has(set.CRYSTAL.get()))
                    .save(solarOut);

            // Solar efficiency modifier recipes
            this.shaped(
                            RecipeCategory.MISC,
                            set.EFFICIENCY_MOD.get(),
                            1
                    )
                    .pattern("CrC")
                    .pattern("rMr")
                    .pattern("CrC")
                    .define('C', set.CRYSTAL.get())
                    .define('r', Items.REDSTONE_BLOCK)
                    .define('M', i > 0 ? allSolarSets.get(i - 1).EFFICIENCY_MOD.get() : ModBlocks.NULL_MOD.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.NULL_MOD.get()))
                    .save(solarOut);

            // Solar weather modifier recipes
            this.shaped(
                            RecipeCategory.MISC,
                            set.WEATHER_MOD.get(),
                            1
                    )
                    .pattern("CpC")
                    .pattern("pMp")
                    .pattern("CpC")
                    .define('C', set.CRYSTAL.get())
                    .define('p', Items.PHANTOM_MEMBRANE)
                    .define('M', i > 0 ? allSolarSets.get(i - 1).WEATHER_MOD.get() : ModBlocks.NULL_MOD.get())
                    .unlockedBy("hasItem", this.has(ModBlocks.NULL_MOD.get()))
                    .save(solarOut);

            this.shapeless(
                            RecipeCategory.MISC,
                            set.CRYSTAL.get(),
                            9
                    )
                    .requires(set.CRYSTAL_BLOCK.get())
                    .unlockedBy("hasItem", this.has(set.CRYSTAL_BLOCK.get()))
                    .save(solarOut, recipeKey("solar_" + set.name + "_crystal_from_block"));
        }

        RecipeOutput ultimateSolarOut = feature(this.output, "solar_panel.ultimate");

        this.shaped(
                        RecipeCategory.MISC,
                        SolarSet.ULTIMATE.CRYSTAL_BLOCK.get(),
                        1
                )
                .pattern("CCC")
                .pattern("CPC")
                .pattern("CCC")
                .define('C', SolarSet.ROSARIUM.CRYSTAL_BLOCK.get())
                .define('P', Items.NETHER_STAR)
                .unlockedBy("hasItem", this.has(SolarSet.ROSARIUM.CRYSTAL_BLOCK.get()))
                .save(ultimateSolarOut);

        this.shaped(
                        RecipeCategory.MISC,
                        SolarSet.ULTIMATE.CONTROLLER.get(),
                        1
                )
                .pattern("GGG")
                .pattern("GCG")
                .pattern("BOB")
                .define('G', ModBlocks.GLASS_PANEL.get())
                .define('B', SolarSet.ULTIMATE.CRYSTAL_BLOCK.get())
                .define('O', Blocks.DAYLIGHT_DETECTOR)
                .define('C', SolarSet.ROSARIUM.CONTROLLER.get())
                .unlockedBy("hasItem", this.has(SolarSet.ULTIMATE.CRYSTAL_BLOCK.get()))
                .save(ultimateSolarOut);

        this.shaped(
                        RecipeCategory.MISC,
                        SolarSet.ULTIMATE.FRAME.get(),
                        1
                )
                .pattern("BOB")
                .pattern("OFO")
                .pattern("BOB")
                .define('B', Items.NETHER_STAR)
                .define('O', Items.GOLD_INGOT)
                .define('F', SolarSet.ROSARIUM.FRAME.get())
                .unlockedBy("hasItem", this.has(SolarSet.ROSARIUM.FRAME.get()))
                .save(ultimateSolarOut);

        this.shaped(
                        RecipeCategory.MISC,
                        SolarSet.ULTIMATE.EFFICIENCY_MOD.get(),
                        1
                )
                .pattern("CcC")
                .pattern("cMc")
                .pattern("CcC")
                .define('C', Items.NETHER_STAR)
                .define('c', Blocks.REDSTONE_BLOCK)
                .define('M', SolarSet.ROSARIUM.EFFICIENCY_MOD.get())
                .unlockedBy("hasItem", this.has(SolarSet.ROSARIUM.EFFICIENCY_MOD.get()))
                .save(ultimateSolarOut);

        this.shaped(
                        RecipeCategory.MISC,
                        SolarSet.ULTIMATE.WEATHER_MOD.get(),
                        1
                )
                .pattern("CcC")
                .pattern("cMc")
                .pattern("CcC")
                .define('C', Items.NETHER_STAR)
                .define('c', Items.PHANTOM_MEMBRANE)
                .define('M', SolarSet.ROSARIUM.WEATHER_MOD.get())
                .unlockedBy("hasItem", this.has(SolarSet.ROSARIUM.WEATHER_MOD.get()))
                .save(ultimateSolarOut);

        List<WeightedStack> OVERWORLD = List.of(
                new WeightedStack(Items.EMERALD_ORE, 1f),
                new WeightedStack(Items.DIAMOND_ORE, 2f),
                new WeightedStack(Items.GOLD_ORE, 4f),
                new WeightedStack(Items.REDSTONE_ORE, 6f),
                new WeightedStack(Items.LAPIS_ORE, 6f),
                new WeightedStack(Items.IRON_ORE, 8f),
                new WeightedStack(Items.COPPER_ORE, 12f),
                new WeightedStack(Items.COAL_ORE, 16f)
        );

        List<WeightedStack> DEEPSLATE = List.of(
                new WeightedStack(Items.DEEPSLATE_EMERALD_ORE, 0.5f),
                new WeightedStack(Items.DEEPSLATE_DIAMOND_ORE, 1f),
                new WeightedStack(Items.DEEPSLATE_GOLD_ORE, 2f),
                new WeightedStack(Items.DEEPSLATE_REDSTONE_ORE, 3f),
                new WeightedStack(Items.DEEPSLATE_LAPIS_ORE, 3f),
                new WeightedStack(Items.DEEPSLATE_IRON_ORE, 4f),
                new WeightedStack(Items.DEEPSLATE_COPPER_ORE, 6f),
                new WeightedStack(Items.DEEPSLATE_COAL_ORE, 8f)
        );

        for (WeightedStack stack : OVERWORLD) {
            MinerRecipe.Builder.builder(stack, 1, Level.OVERWORLD).save(this.output);
        }

        for (WeightedStack stack : DEEPSLATE) {
            MinerRecipe.Builder.builder(stack, 1, Level.OVERWORLD).save(this.output);
        }

        List<WeightedStack> NETHER = List.of(
                new WeightedStack(Items.NETHER_QUARTZ_ORE, 10f),
                new WeightedStack(Items.NETHER_GOLD_ORE, 5f),
                new WeightedStack(Items.ANCIENT_DEBRIS, 0.1f)
        );

        for (WeightedStack stack : NETHER) {
            MinerRecipe.Builder.builder(stack, 1, Level.NETHER).save(this.output);
        }

        RecipeOutput miningOutput = this.output.withConditions(new ModLoadedCondition("allthemodium"));

        for (WeightedStack stack : OVERWORLD) {
            MinerRecipe.Builder.builder(stack.copy(), 1, MINING).save(miningOutput);
        }

        for (WeightedStack stack : DEEPSLATE) {
            MinerRecipe.Builder.builder(stack.copy(), 1, MINING).save(miningOutput);
        }

        MinerRecipe.Builder.builder(new WeightedStack(Items.NETHER_QUARTZ_ORE, 6f), 1, MINING).save(miningOutput);
        MinerRecipe.Builder.builder(new WeightedStack(Items.ANCIENT_DEBRIS, 0.1f), 1, MINING).save(miningOutput);

        List<CrystalSet> gemSets = CrystalSet.sets();
        for (int i = 0; i < gemSets.size(); i++) {
            CrystalSet set = gemSets.get(i);
            if (set.CRYSTAL == null) {
                continue;
            }

            int tier = Math.max(1, i);

            MinerRecipe.Builder.builder(new WeightedStack(set.CRYSTAL.get(), GEM_WEIGHT_OVERWORLD), tier, Level.OVERWORLD).save(this.output);
            MinerRecipe.Builder.builder(new WeightedStack(set.CRYSTAL.get(), GEM_WEIGHT_NETHER), tier, Level.NETHER).save(this.output);
            MinerRecipe.Builder.builder(new WeightedStack(set.CRYSTAL.get(), GEM_WEIGHT_MINING), tier, MINING).save(miningOutput);
        }

        MinerRecipe.Builder.builder(
                new WeightedStack(ModItems.ULTIMATE_STELLAR_CORE.get(), 0.000005f), 8, false, Level.END
        ).save(this.output);

        MinerRecipe.Builder.builder(
                new WeightedStack(ModItems.ULTIMATE_STELLAR_CORE.get(), 1.0f), 9, false, Level.END
        ).save(this.output);


        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.FACE_CONFIGURATOR.get(),
                        1
                )
                .pattern("  I")
                .pattern(" R ")
                .pattern("I  ")
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy("hasItem", this.has(Items.IRON_INGOT))
                .save(feature(this.output, "face_configurator"));

        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.STORAGE_UPGRADE_MK1.get(),
                        1
                )
                .pattern("GGG")
                .pattern("GDG")
                .pattern("GGG")
                .define('D', Items.DIAMOND_BLOCK)
                .define('G', CrystalSet.CITRINETINE.CRYSTAL.get())
                .unlockedBy("hasItem", this.has(CrystalSet.CITRINETINE.CRYSTAL.get()))
                .save(feature(this.output, "storage_upgrades.mk1"));

        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.STORAGE_UPGRADE_MK2.get(),
                        1
                )
                .pattern("CTC")
                .pattern("TST")
                .pattern("CCC")
                .define('S', Items.NETHERITE_BLOCK)
                .define('T', ModItems.STORAGE_UPGRADE_MK1.get())
                .define('C', CrystalSet.CAERIUM.CRYSTAL.get())
                .unlockedBy("hasItem", this.has(ModItems.STORAGE_UPGRADE_MK1.get()))
                .save(feature(this.output, "storage_upgrades.mk2"));

        this.shaped(
                        RecipeCategory.MISC,
                        ModItems.STORAGE_UPGRADE_MK3.get(),
                        1
                )
                .pattern("CTC")
                .pattern("TST")
                .pattern("CCC")
                .define('S', Items.NETHER_STAR)
                .define('T', ModItems.STORAGE_UPGRADE_MK2.get())
                .define('C', ModItems.ULTIMATE_STELLAR_CORE.get())
                .unlockedBy("hasItem", this.has(ModItems.STORAGE_UPGRADE_MK2.get()))
                .save(feature(this.output, "storage_upgrades.mk3"));


    }

    private static ResourceKey<Recipe<?>> recipeKey(String path) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, path));
    }

    /**
     * 26.1.2: {@link RecipeProvider} no longer implements {@code DataProvider}; the {@code Runner} nested
     * class is what gets registered with the {@link net.minecraft.data.DataGenerator}.
     */
    public static final class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new ModRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Void Miners Remastered Recipes";
        }
    }
}