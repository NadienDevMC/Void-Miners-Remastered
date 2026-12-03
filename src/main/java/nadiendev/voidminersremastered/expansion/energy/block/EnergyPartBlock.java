package nadiendev.voidminersremastered.expansion.energy.block;

import nadiendev.voidminersremastered.expansion.energy.common.FeatureGate;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/** Structural block of a multiblock (conduits, cells, lenses...). Only shows a tooltip and the "disabled" message. */
public class EnergyPartBlock extends ColoredBlock implements EnergyTooltipBlock {
    private final String featureKey;
    private final String tooltipKey;

    public EnergyPartBlock(Properties properties, CustomColorUtil color, String featureKey, String tooltipKey) {
        super(properties, color);
        this.featureKey = featureKey;
        this.tooltipKey = tooltipKey;
    }

    public String getFeatureKey() {
        return featureKey;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (FeatureGate.blocked(featureKey, level, player)) return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
        return InteractionResult.PASS;
    }

    @Override
    public void appendEnergyTooltip(Consumer<Component> tooltip) {
        if (tooltipKey != null) tooltip.accept(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
