package nadiendev.voidminersremastered.common.compat.jei;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.server.recipe.MinerRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@mezz.jei.api.JeiPlugin
public class JeiPlugin implements IModPlugin {
    /** Every miner category: Void Miner tiers first, then the Void Resourceful Laser kinds/tiers (enabled families only). */
    List<MinerCategory> tiers = new ArrayList<>();

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID, "jei_plugin");
    }

    private static Block controller(MinerKind kind, int index) {
        if (kind == MinerKind.ORE) return CrystalSet.sets().get(index).CONTROLLER.get();
        return MiningContent.LASERS.get(index).get();
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        List<CrystalSet> sets = CrystalSet.sets();
        tiers = new ArrayList<>();
        for (MinerKind kind : List.of(MinerKind.ORE, MinerKind.RESOURCE, MinerKind.BOTANIC, MinerKind.MOB)) {
            if (kind != MinerKind.ORE && !FeatureConfig.isEnabled(kind.featureRoot)) continue;
            for (int i = 0; i < sets.size(); i++) {
                tiers.add(
                    new MinerCategory(
                        registration.getJeiHelpers().getGuiHelper(),
                        controller(kind, i),
                        i + 1,
                        kind
                    )
                );
            }
        }

        registration.addRecipeCategories(
            tiers.toArray(new MinerCategory[]{})
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // 26.1.2: there is no client-side recipe manager any more (Level#getRecipeManager and
        // RecipeManager#getAllRecipesFor were both removed). The miner recipes reach the client through
        // NeoForge's opt-in recipe sync; see MinerRecipeSync / MinerRecipeSyncClient.
        List<MinerRecipe> minerRecipes = MinerRecipeSync.clientRecipes();

        if (minerRecipes.isEmpty()) {
            VoidMinersRemastered.LOGGER.warn(
                    "No miner recipes were mirrored to the client, JEI miner categories will be empty.");
        }

        for (MinerCategory category : tiers) {
            category.setAllRecipes(minerRecipes);
            addRecipeToCategory(category, minerRecipes, registration);
        }
    }

    public void addRecipeToCategory(MinerCategory category, List<MinerRecipe> recipes, IRecipeRegistration registration) {

        Comparator<MinerRecipe> alphabetical = Comparator.comparing(MinerRecipe::dimension);
        Comparator<MinerRecipe> weight = Comparator.comparing((recipe) -> recipe.output().weight);
        weight = weight.reversed();

        List<MinerRecipe> foundRecipes = recipes.stream()
            .filter(category::accepts)
            .sorted(alphabetical.thenComparing(weight))
            .toList();

        registration.addRecipes(
            category.getRecipeType(),
            foundRecipes
        );
    }


    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MinerCategory category : tiers) {
            registration.addRecipeCatalyst(
                category.blockIcon.asItem().getDefaultInstance(),
                category.getRecipeType()
            );
            // laser categories: the kind modifier that unlocks the kind is a catalyst too (if its feature is on)
            if (category.kind != MinerKind.ORE && FeatureConfig.isEnabled(category.kind.featureRoot)) {
                registration.addRecipeCatalyst(
                    new ItemStack(MiningContent.KIND_MODIFIERS.get(category.kind).get()),
                    category.getRecipeType()
                );
            }
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
    }

    /** Hides every item whose feature is disabled in voidminers-features.json5. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        List<ItemStack> hidden = BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(VoidMinersRemastered.MODID))
                .filter(item -> !FeatureConfig.isItemEnabled(item))
                .map(ItemStack::new)
                .toList();
        if (!hidden.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
    }
}
