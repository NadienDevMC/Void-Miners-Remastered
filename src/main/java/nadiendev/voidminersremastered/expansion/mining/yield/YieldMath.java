package nadiendev.voidminersremastered.expansion.mining.yield;

import nadiendev.voidminersremastered.common.compat.jei.MinerRecipeSync;
import nadiendev.voidminersremastered.server.recipe.MinerRecipe;
import nadiendev.voidminersremastered.server.recipe.WeightedStack;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Exact chance of every output of a miner: weight / total weight.
 * Same formula as {@code MinerControllerBE#getWeightedItem}, so the numbers shown are the real ones.
 */
public final class YieldMath {
    private YieldMath() {}

    public record Entry(ItemStack stack, float baseWeight, float weight, double percent, boolean boosted) {}

    /**
     * Client side: there is no client recipe manager in 26.1.2, the miner recipes are mirrored by
     * {@link MinerRecipeSync} (opt-in recipe sync).
     */
    public static List<MinerRecipe> allRecipes() {
        return MinerRecipeSync.clientRecipes();
    }

    /** Every dimension that has at least one recipe for this kind and tier. */
    public static List<ResourceKey<Level>> dimensions(List<MinerRecipe> recipes, String kind, int tier) {
        Set<ResourceKey<Level>> set = new LinkedHashSet<>();
        set.add(Level.OVERWORLD);
        for (MinerRecipe recipe : recipes) {
            if (recipe.appliesTo(kind, tier)) set.add(recipe.dimension());
        }
        List<ResourceKey<Level>> list = new ArrayList<>(set);
        list.sort(Comparator.comparing(key -> key.identifier().toString()));
        return list;
    }

    public static List<Entry> compute(List<MinerRecipe> recipes, String kind, int tier, ResourceKey<Level> dimension) {
        List<WeightedStack> outputs = new ArrayList<>();
        List<Float> base = new ArrayList<>();
        for (MinerRecipe recipe : recipes) {
            if (!recipe.appliesTo(kind, tier, dimension)) continue;
            WeightedStack output = recipe.output();
            outputs.add(output);
            base.add(output.weight);
        }

        double total = 0;
        for (WeightedStack output : outputs) total += output.weight;

        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < outputs.size(); i++) {
            WeightedStack output = outputs.get(i);
            double percent = total <= 0 ? 0 : output.weight / total * 100.0;
            entries.add(new Entry(output.stack(), base.get(i), output.weight, percent, output.weight != base.get(i)));
        }
        entries.sort(Comparator.comparingDouble(Entry::percent).reversed());
        return entries;
    }

    /** Chance (%) of one recipe for a miner of this kind/tier in the recipe's own dimension. */
    public static double percentOf(List<MinerRecipe> recipes, MinerRecipe recipe, int tier) {
        List<WeightedStack> outputs = new ArrayList<>();
        WeightedStack mine = null;
        for (MinerRecipe other : recipes) {
            if (!other.appliesTo(recipe.kind(), tier, recipe.dimension())) continue;
            WeightedStack output = other.output();
            outputs.add(output);
            if (other == recipe) mine = output;
        }
        if (mine == null) return 0;
        double total = 0;
        for (WeightedStack output : outputs) total += output.weight;
        return total <= 0 ? 0 : mine.weight / total * 100.0;
    }

    public static String format(double percent) {
        if (percent >= 10) return String.format("%.1f%%", percent);
        if (percent >= 0.01) return String.format("%.2f%%", percent);
        if (percent <= 0) return "0%";
        return String.format("%.4f%%", percent);
    }
}
