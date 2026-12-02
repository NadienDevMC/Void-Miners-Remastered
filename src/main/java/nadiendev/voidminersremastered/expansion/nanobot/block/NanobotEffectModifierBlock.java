package nadiendev.voidminersremastered.expansion.nanobot.block;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Goes in a modifier slot of a Nanite Spire or Nanite Tether. Each copy of the same effect adds one level. */
public class NanobotEffectModifierBlock extends ColoredBlock {
    public final NanobotEffect effect;

    public NanobotEffectModifierBlock(Properties properties, NanobotEffect effect, ColorUtil color) {
        super(properties, color);
        this.effect = effect;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!FeatureConfig.isEnabled(effect.featureKey())) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_modifier.effect",
                Component.translatable("nanobot_effect.voidminersremastered." + effect.id)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_modifier.stacking",
                NanobotConfig.get().effectCap(effect)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_modifier.cost",
                NanobotConfig.get().CONSUMPTION_PER_MODIFIER).withStyle(ChatFormatting.YELLOW));
        if (!FeatureConfig.isEnabled(effect.featureKey())) {
            tooltip.add(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
