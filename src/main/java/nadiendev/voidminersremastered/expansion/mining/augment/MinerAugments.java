package nadiendev.voidminersremastered.expansion.mining.augment;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.MiningConfig;
import nadiendev.voidminersremastered.server.recipe.WeightedStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Void Resonator math shared by the miners. */
public final class MinerAugments {
    private MinerAugments() {}

    /**
     * Result of a resonator on one miner cycle.
     *
     * @param forced   output forced by a guaranteed resonator, or null
     * @param consumed true if one charge must be used
     */
    public record ResonatorResult(@Nullable ItemStack forced, boolean consumed) {
        public static final ResonatorResult NONE = new ResonatorResult(null, false);
    }

    /**
     * Applies a loaded resonator to the cycle's outputs (weights are changed in place for boost resonators).
     * The resonator only works (and only uses a charge) if the miner can produce its target here.
     */
    public static ResonatorResult applyResonator(List<WeightedStack> outputs, ItemStack resonator, int charges) {
        if (charges <= 0 || resonator.isEmpty() || !(resonator.getItem() instanceof ResonatorItem item)) return ResonatorResult.NONE;
        if (!FeatureConfig.isEnabled(item.featureKey())) return ResonatorResult.NONE;
        MiningConfig.ResonatorSettings settings = MiningConfig.get().resonator(item.resonatorId());
        if (settings == null) return ResonatorResult.NONE;

        Item target = item.target();
        WeightedStack found = null;
        for (WeightedStack output : outputs) {
            if (output.stack().is(target)) {
                found = output;
                break;
            }
        }
        if (found == null) return ResonatorResult.NONE;

        if (settings.guaranteed()) {
            return new ResonatorResult(found.stack().copy(), true);
        }
        for (WeightedStack output : outputs) {
            if (output.stack().is(target)) output.weight *= Math.max(0f, settings.weightMultiplier());
        }
        return new ResonatorResult(null, true);
    }
}
