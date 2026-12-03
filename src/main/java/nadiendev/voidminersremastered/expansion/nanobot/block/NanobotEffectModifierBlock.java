package nadiendev.voidminersremastered.expansion.nanobot.block;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/** Goes in a modifier slot of a Nanite Spire or Nanite Tether. Each copy of the same effect adds one level. */
public class NanobotEffectModifierBlock extends ColoredBlock {
    public final NanobotEffect effect;

    public NanobotEffectModifierBlock(Properties properties, NanobotEffect effect, CustomColorUtil color) {
        super(properties, color);
        this.effect = effect;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!FeatureConfig.isEnabled(effect.featureKey())) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    /** Block#appendHoverText is gone in 26.1.2: NanobotBlockItem forwards the tooltip lines from here. */
    public void appendTooltip(Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_modifier.effect",
                Component.translatable("nanobot_effect.voidminersremastered." + effect.id)).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_modifier.stacking",
                NanobotConfig.get().effectCap(effect)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_modifier.cost",
                NanobotConfig.get().CONSUMPTION_PER_MODIFIER).withStyle(ChatFormatting.YELLOW));
        if (!FeatureConfig.isEnabled(effect.featureKey())) {
            tooltip.accept(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
        }
    }
}
