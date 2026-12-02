package nadiendev.voidminersremastered.expansion.mining.yield;

import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.client.MiningClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Yield Oracle: shows the exact % of every output of a miner for a tier + dimension.
 * Right-click in the air: free browser. Right-click a miner controller: opens with that miner's settings.
 */
public class YieldOracleItem extends Item {
    public YieldOracleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            MiningClientHooks.openYieldOracle(MinerKind.ORE, 1, level.dimension());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voidminers.mining.yield_oracle").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
