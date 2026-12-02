package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.common.condition.FeatureEnabledCondition;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyItems;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Recipes of the energy module; every one is wrapped in a feature_enabled condition. */
public class EnergyRecipeProvider extends RecipeProvider {
    public EnergyRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    /** RecipeProvider#getName is final ("Recipes"), so the provider is wrapped to get a unique name. */
    public static DataProvider named(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        EnergyRecipeProvider provider = new EnergyRecipeProvider(output, registries);
        return new DataProvider() {
            @Override
            public CompletableFuture<?> run(CachedOutput cache) {
                return provider.run(cache);
            }

            @Override
            public String getName() {
                return "Energy Recipes: " + VoidMinersRemastered.MODID;
            }
        };
    }

    private static RecipeOutput when(RecipeOutput output, String feature) {
        return output.withConditions(new FeatureEnabledCondition(feature));
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        List<CrystalSet> sets = CrystalSet.sets();

        for (int i = 0; i < sets.size(); i++) {
            CrystalSet set = sets.get(i);
            String tier = set.name;
            boolean ultimate = set.CRYSTAL == null;
            ItemLike crystal = ultimate ? Items.NETHER_STAR : set.CRYSTAL.get();
            ItemLike modifierCrystal = ultimate ? set.CRYSTAL_BLOCK.get() : set.CRYSTAL.get();

            // controllers
            for (MachineKind kind : MachineKind.values()) {
                ItemLike previous = i == 0 ? ModBlocks.FRAME_BASE.get() : EnergyBlocks.controller(kind, sets.get(i - 1).name).get();
                ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.controller(kind, tier).get())
                        .pattern("CXC")
                        .pattern("XPX")
                        .pattern("BOB")
                        .define('C', crystal)
                        .define('X', kindIngredient(kind))
                        .define('P', previous)
                        .define('B', set.CRYSTAL_BLOCK.get())
                        .define('O', Blocks.OBSIDIAN)
                        .unlockedBy("has_item", has(set.CRYSTAL_BLOCK.get()))
                        .save(when(output, kind.featureKey(tier)));
            }

            // tempest modifiers
            ItemLike previousRain = i == 0 ? ModBlocks.NULL_MOD.get() : EnergyBlocks.RAINFALL_CONDENSERS.get(sets.get(i - 1).name).get();
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.RAINFALL_CONDENSERS.get(tier).get())
                    .pattern("CWC")
                    .pattern("WMW")
                    .pattern("CWC")
                    .define('C', modifierCrystal)
                    .define('W', Items.PRISMARINE_SHARD)
                    .define('M', previousRain)
                    .unlockedBy("has_item", has(ModBlocks.NULL_MOD.get()))
                    .save(when(output, MachineKind.TEMPEST_COLLECTOR.featureKey(tier)));

            ItemLike previousIon = i == 0 ? ModBlocks.NULL_MOD.get() : EnergyBlocks.ION_SIPHONS.get(sets.get(i - 1).name).get();
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.ION_SIPHONS.get(tier).get())
                    .pattern("CWC")
                    .pattern("WMW")
                    .pattern("CWC")
                    .define('C', modifierCrystal)
                    .define('W', Items.COPPER_INGOT)
                    .define('M', previousIon)
                    .unlockedBy("has_item", has(ModBlocks.NULL_MOD.get()))
                    .save(when(output, MachineKind.TEMPEST_COLLECTOR.featureKey(tier)));
        }

        // structural parts
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.STORM_CONDUIT.get(), 4)
                .pattern("CRC")
                .pattern("CFC")
                .pattern("CRC")
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .define('F', ModBlocks.FRAME_BASE.get())
                .unlockedBy("has_item", has(ModBlocks.FRAME_BASE.get()))
                .save(when(output, MachineKind.TEMPEST_COLLECTOR.id));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.STORM_SPIRE.get())
                .pattern(" L ")
                .pattern("CDC")
                .pattern(" F ")
                .define('L', Items.LIGHTNING_ROD)
                .define('C', Blocks.COPPER_BLOCK)
                .define('D', Items.DIAMOND)
                .define('F', ModBlocks.FRAME_BASE.get())
                .unlockedBy("has_item", has(ModBlocks.FRAME_BASE.get()))
                .save(when(output, MachineKind.TEMPEST_COLLECTOR.id));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.VOID_CELL.get(), 2)
                .pattern("QRQ")
                .pattern("RER")
                .pattern("QRQ")
                .define('Q', Items.QUARTZ)
                .define('R', Blocks.REDSTONE_BLOCK)
                .define('E', Items.ENDER_PEARL)
                .unlockedBy("has_item", has(Blocks.REDSTONE_BLOCK))
                .save(when(output, MachineKind.VOID_RESERVOIR.id));

        // wireless cards
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyItems.INFINITE_RANGE_CARD.get())
                .pattern("CEC")
                .pattern("EDE")
                .pattern("CEC")
                .define('C', CrystalSet.ROSARIUM.CRYSTAL.get())
                .define('E', Items.ENDER_PEARL)
                .define('D', Items.DIAMOND)
                .unlockedBy("has_item", has(CrystalSet.ROSARIUM.CRYSTAL.get()))
                .save(when(output, "wireless.infinite_range_card"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyItems.DIMENSIONAL_CARD.get())
                .pattern("ECE")
                .pattern("CIC")
                .pattern("ECE")
                .define('E', Items.END_CRYSTAL)
                .define('C', CrystalSet.ROSARIUM.CRYSTAL.get())
                .define('I', EnergyItems.INFINITE_RANGE_CARD.get())
                .unlockedBy("has_item", has(EnergyItems.INFINITE_RANGE_CARD.get()))
                .save(when(output, "wireless.dimensional_card"));

        // cooling
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.COOLANT_VENTS.get(CoolingBlock.Grade.HYDRO).get())
                .pattern("IPI")
                .pattern("PNP")
                .pattern("IPI")
                .define('I', Items.IRON_INGOT)
                .define('P', Items.PRISMARINE_SHARD)
                .define('N', ModBlocks.NULL_MOD.get())
                .unlockedBy("has_item", has(ModBlocks.NULL_MOD.get()))
                .save(when(output, CoolingBlock.Grade.HYDRO.featureKey()));

        coolant(output, CoolingBlock.Grade.FROST, Blocks.PACKED_ICE, Items.IRON_INGOT, CoolingBlock.Grade.HYDRO);
        coolant(output, CoolingBlock.Grade.CRYO, Blocks.BLUE_ICE, Items.DIAMOND, CoolingBlock.Grade.FROST);
        coolant(output, CoolingBlock.Grade.STASIS, Blocks.BLUE_ICE, Items.END_CRYSTAL, CoolingBlock.Grade.CRYO);
    }

    private void coolant(RecipeOutput output, CoolingBlock.Grade grade, ItemLike ice, ItemLike corner, CoolingBlock.Grade previous) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, EnergyBlocks.COOLANT_VENTS.get(grade).get())
                .pattern("CIC")
                .pattern("IVI")
                .pattern("CIC")
                .define('C', corner)
                .define('I', ice)
                .define('V', EnergyBlocks.COOLANT_VENTS.get(previous).get())
                .unlockedBy("has_item", has(EnergyBlocks.COOLANT_VENTS.get(previous).get()))
                .save(when(output, grade.featureKey()));
    }

    private static ItemLike kindIngredient(MachineKind kind) {
        return switch (kind) {
            case TEMPEST_COLLECTOR -> Items.LIGHTNING_ROD;
            case VOID_RESERVOIR -> Blocks.REDSTONE_BLOCK;
        };
    }
}
