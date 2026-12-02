package nadiendev.voidminersremastered.expansion.mining;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.augment.ResonatorItem;
import nadiendev.voidminersremastered.expansion.mining.client.MiningClientHooks;
import nadiendev.voidminersremastered.expansion.mining.yield.YieldOracleItem;
import nadiendev.voidminersremastered.world.block.entity.MinerControllerBE;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Item interactions the mining expansion adds to every miner controller (Void Miner and the new miners). */
public final class MiningHooks {
    private MiningHooks() {}

    /** Returns null when the item is not one of ours (the controller keeps its normal behaviour). */
    @Nullable
    public static ItemInteractionResult useItemOnMiner(ItemStack stack, Level level, Player player, InteractionHand hand,
                                                       @Nullable MinerControllerBE miner, String minerFeatureKey) {
        if (miner == null || stack.isEmpty()) return null;

        if (stack.getItem() instanceof YieldOracleItem) {
            if (level.isClientSide) {
                MiningClientHooks.openYieldOracle(oracleKind(miner), Math.max(1, miner.getMinerTier()), level.dimension());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!(stack.getItem() instanceof ResonatorItem)) return null;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        if (!FeatureConfig.isEnabled(minerFeatureKey)) {
            player.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.CONSUME;
        }

        int used = miner.loadResonator(stack);
        if (used <= 0) {
            player.displayClientMessage(Component.translatable("client_message.voidminers.mining.resonator_rejected").withStyle(ChatFormatting.RED), true);
        } else {
            if (!player.getAbilities().instabuild) stack.shrink(used);
            player.displayClientMessage(Component.translatable("client_message.voidminers.mining.resonator_loaded",
                    miner.getResonatorCharges()), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    /** Recipe kind shown first by the Yield Oracle for this miner (the first installed kind modifier for the laser). */
    private static MinerKind oracleKind(MinerControllerBE miner) {
        if (miner.kind() != MinerKind.LASER) return miner.kind();
        return miner.getActiveKinds().stream().findFirst().orElse(MinerKind.RESOURCE);
    }
}
