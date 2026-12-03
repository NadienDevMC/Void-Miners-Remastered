package nadiendev.voidminersremastered.expansion.mining.yield;

import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.client.MiningClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Yield Oracle: shows the exact % of every output of a miner for a tier + dimension.
 * Right-click in the air: free browser. Right-click a miner controller: opens with that miner's settings.
 */
public class YieldOracleItem extends Item {
    public YieldOracleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            MiningClientHooks.openYieldOracle(MinerKind.ORE, 1, level.dimension());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.yield_oracle").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
