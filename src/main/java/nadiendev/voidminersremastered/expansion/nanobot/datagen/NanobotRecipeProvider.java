package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.common.condition.FeatureEnabledCondition;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Recipes of the nanobot module. Every recipe carries the FeatureEnabledCondition of its feature. */
public class NanobotRecipeProvider extends RecipeProvider {
    public NanobotRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    private static RecipeOutput feature(RecipeOutput output, String key) {
        return output.withConditions(new FeatureEnabledCondition(key));
    }

    private static CrystalSet set(String tier) {
        for (CrystalSet set : CrystalSet.sets()) {
            if (set.name.equals(tier)) return set;
        }
        throw new IllegalStateException("Unknown tier " + tier);
    }

    /** The tier's crystal item (the ultimate tier has none, it uses the Ultimate Stellar Core). */
    private static ItemLike crystal(String tier) {
        CrystalSet set = set(tier);
        return set.CRYSTAL != null ? set.CRYSTAL.get() : ModItems.ULTIMATE_STELLAR_CORE.get();
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        beacons(output);
        modifiers(output);
        gear(output);
    }

    private void beacons(RecipeOutput output) {
        List<String> tiers = VoidMinersRemastered.TIERS;
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            CrystalSet set = set(tier);
            Item spire = NanobotContent.SPIRES.get(tier).get().asItem();
            Item tether = NanobotContent.TETHERS.get(tier).get().asItem();

            if (i == 0) {
                ShapedRecipeBuilder.shaped(RecipeCategory.MISC, spire)
                        .pattern("CNC")
                        .pattern("FBF")
                        .pattern("CNC")
                        .define('C', crystal(tier))
                        .define('N', ModBlocks.NULL_MOD.get())
                        .define('F', set.FRAME.get())
                        .define('B', Items.BEACON)
                        .unlockedBy("has_beacon", has(Items.BEACON))
                        .save(feature(output, "nanobot_beacon_area." + tier));
            } else {
                Item previous = NanobotContent.SPIRES.get(tiers.get(i - 1)).get().asItem();
                ShapedRecipeBuilder.shaped(RecipeCategory.MISC, spire)
                        .pattern("CKC")
                        .pattern("FPF")
                        .pattern("CKC")
                        .define('C', crystal(tier))
                        .define('K', set.CRYSTAL_BLOCK.get())
                        .define('F', set.FRAME.get())
                        .define('P', previous)
                        .unlockedBy("has_previous_spire", has(previous))
                        .save(feature(output, "nanobot_beacon_area." + tier));
            }

            // the personal beacon is made from the area beacon of the same tier
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, tether)
                    .pattern(" E ")
                    .pattern("CSC")
                    .pattern(" L ")
                    .define('E', Items.ENDER_EYE)
                    .define('C', crystal(tier))
                    .define('S', spire)
                    .define('L', Items.LODESTONE)
                    .unlockedBy("has_spire", has(spire))
                    .save(feature(output, "nanobot_beacon_personal." + tier));
        }
    }

    private void modifiers(RecipeOutput output) {
        for (NanobotEffect effect : NanobotEffect.values()) {
            ItemLike[] ingredients = ingredients(effect);
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, NanobotContent.MODIFIERS.get(effect).get())
                    .pattern("GIG")
                    .pattern("INI")
                    .pattern("GIG")
                    .define('I', ingredients[0])
                    .define('G', ingredients[1])
                    .define('N', ModBlocks.NULL_MOD.get())
                    .unlockedBy("has_null_modifier", has(ModBlocks.NULL_MOD.get()))
                    .save(feature(output, effect.featureKey()));
        }
    }

    /** {main ingredient, corner ingredient} of every effect modifier. */
    private static ItemLike[] ingredients(NanobotEffect effect) {
        return switch (effect) {
            case SPEED -> new ItemLike[]{Items.SUGAR, Items.GLOWSTONE_DUST};
            case HASTE -> new ItemLike[]{Items.GOLD_INGOT, Items.REDSTONE};
            case STRENGTH -> new ItemLike[]{Items.BLAZE_POWDER, Items.GLOWSTONE_DUST};
            case RESISTANCE -> new ItemLike[]{Items.OBSIDIAN, Items.IRON_INGOT};
            case REGENERATION -> new ItemLike[]{Items.GHAST_TEAR, Items.GLOWSTONE_DUST};
            case JUMP_BOOST -> new ItemLike[]{Items.RABBIT_FOOT, Items.SLIME_BALL};
            case NIGHT_VISION -> new ItemLike[]{Items.GOLDEN_CARROT, Items.GLOWSTONE_DUST};
            case WATER_BREATHING -> new ItemLike[]{Items.PUFFERFISH, Items.PRISMARINE_SHARD};
            case FIRE_RESISTANCE -> new ItemLike[]{Items.MAGMA_CREAM, Items.GLOWSTONE_DUST};
            case LUCK -> new ItemLike[]{Items.EMERALD, Items.LAPIS_LAZULI};
            case DOLPHINS_GRACE -> new ItemLike[]{Items.PRISMARINE_CRYSTALS, Items.NAUTILUS_SHELL};
            case SLOW_FALLING -> new ItemLike[]{Items.PHANTOM_MEMBRANE, Items.FEATHER};
            case HEALTH_BOOST -> new ItemLike[]{Items.GOLDEN_APPLE, Items.GLISTERING_MELON_SLICE};
            case FLIGHT -> new ItemLike[]{Items.PHANTOM_MEMBRANE, Items.DIAMOND_BLOCK};
            case FLIGHT_SPEED -> new ItemLike[]{Items.FEATHER, Items.SUGAR};
            case SATURATION -> new ItemLike[]{Items.COOKED_BEEF, Items.HAY_BLOCK};
        };
    }

    private void gear(RecipeOutput output) {
        ItemLike crystal = crystal("azurine");
        String armorKey = "nanobot_gear.armor";

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, NanobotContent.ARMOR.get("helmet").get())
                .pattern("CCC").pattern("CRC")
                .define('C', crystal).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_crystal", has(crystal)).save(feature(output, armorKey));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, NanobotContent.ARMOR.get("chestplate").get())
                .pattern("CRC").pattern("CCC").pattern("CCC")
                .define('C', crystal).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_crystal", has(crystal)).save(feature(output, armorKey));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, NanobotContent.ARMOR.get("leggings").get())
                .pattern("CCC").pattern("CRC").pattern("C C")
                .define('C', crystal).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_crystal", has(crystal)).save(feature(output, armorKey));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, NanobotContent.ARMOR.get("boots").get())
                .pattern("CRC").pattern("C C")
                .define('C', crystal).define('R', Items.REDSTONE_BLOCK)
                .unlockedBy("has_crystal", has(crystal)).save(feature(output, armorKey));

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, NanobotContent.EXCAVATOR.get())
                .pattern("CKC").pattern(" R ").pattern(" B ")
                .define('C', crystal).define('K', Items.NETHERITE_PICKAXE)
                .define('R', Items.REDSTONE_BLOCK).define('B', Items.BLAZE_ROD)
                .unlockedBy("has_crystal", has(crystal)).save(feature(output, "nanobot_gear.excavator"));

        ItemLike moduleCrystal = crystal("caerium");
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, NanobotContent.CAPACITY_MODULE.get())
                .pattern("RCR").pattern("CNC").pattern("RCR")
                .define('R', Items.REDSTONE_BLOCK).define('C', moduleCrystal).define('N', ModBlocks.NULL_MOD.get())
                .unlockedBy("has_crystal", has(moduleCrystal)).save(feature(output, "nanobot_gear.modules"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, NanobotContent.AREA_MODULE.get())
                .pattern("DCD").pattern("CNC").pattern("DCD")
                .define('D', Items.DIAMOND).define('C', moduleCrystal).define('N', ModBlocks.NULL_MOD.get())
                .unlockedBy("has_crystal", has(moduleCrystal)).save(feature(output, "nanobot_gear.modules"));
    }

}
