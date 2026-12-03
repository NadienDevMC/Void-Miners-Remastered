package nadiendev.voidminersremastered.expansion.mining;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.augment.ResonatorItem;
import nadiendev.voidminersremastered.expansion.mining.client.MiningClientHooks;
import nadiendev.voidminersremastered.expansion.mining.yield.YieldOracleItem;
import nadiendev.voidminersremastered.world.block.entity.MinerControllerBE;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Item interactions the mining expansion adds to every miner controller (Void Miner and the new miners). */
public final class MiningHooks {
    private MiningHooks() {}

    /** Action bar message (Player#displayClientMessage is gone in 26.1.2; these calls run server-side). */
    private static void message(Player player, Component component) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(component, true);
        }
    }

    /** Returns null when the item is not one of ours (the controller keeps its normal behaviour). */
    @Nullable
    public static InteractionResult useItemOnMiner(ItemStack stack, Level level, Player player, InteractionHand hand,
                                                   @Nullable MinerControllerBE miner, String minerFeatureKey) {
        if (miner == null || stack.isEmpty()) return null;

        if (stack.getItem() instanceof YieldOracleItem) {
            if (level.isClientSide()) {
                MiningClientHooks.openYieldOracle(oracleKind(miner), Math.max(1, miner.getMinerTier()), level.dimension());
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.SUCCESS_SERVER;
        }

        if (!(stack.getItem() instanceof ResonatorItem)) return null;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (!FeatureConfig.isEnabled(minerFeatureKey)) {
            message(player, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
            return InteractionResult.CONSUME;
        }

        int used = miner.loadResonator(stack);
        if (used <= 0) {
            message(player, Component.translatable("client_message.voidminersremastered.mining.resonator_rejected").withStyle(ChatFormatting.RED));
        } else {
            if (!player.getAbilities().instabuild) stack.shrink(used);
            message(player, Component.translatable("client_message.voidminersremastered.mining.resonator_loaded",
                    miner.getResonatorCharges()));
        }
        return InteractionResult.CONSUME;
    }

    /** Recipe kind shown first by the Yield Oracle for this miner (the first installed kind modifier for the laser). */
    private static MinerKind oracleKind(MinerControllerBE miner) {
        if (miner.kind() != MinerKind.LASER) return miner.kind();
        return miner.getActiveKinds().stream().findFirst().orElse(MinerKind.RESOURCE);
    }
}
