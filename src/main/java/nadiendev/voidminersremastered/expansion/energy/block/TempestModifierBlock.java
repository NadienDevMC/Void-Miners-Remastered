package nadiendev.voidminersremastered.expansion.energy.block;

import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.common.FeatureGate;
import nadiendev.voidminersremastered.init.ModRarities;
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

/**
 * Modifier of the Tempest Collector (NOT a ModifierBlock, so the old controllers never parse it).
 * RAINFALL: passive FE while it rains on the collector. ION: small passive FE in any weather.
 */
public class TempestModifierBlock extends ColoredBlock implements EnergyTooltipBlock {
    public enum Type {
        RAINFALL("rainfall_condenser", "Rainfall Condenser", "Condensador Pluvial"),
        ION("ion_siphon", "Ion Siphon", "Sifón Iónico");

        public final String suffix;
        public final String nameEn;
        public final String nameEs;

        Type(String suffix, String nameEn, String nameEs) {
            this.suffix = suffix;
            this.nameEn = nameEn;
            this.nameEs = nameEs;
        }
    }

    private final String tier;
    private final Type type;

    public TempestModifierBlock(Properties properties, String tier, Type type) {
        super(properties, ModRarities.getColorForCrystal(tier));
        this.tier = tier;
        this.type = type;
    }

    public String getTier() {
        return tier;
    }

    public Type getType() {
        return type;
    }

    public String getFeatureKey() {
        return MachineKind.TEMPEST_COLLECTOR.featureKey(tier);
    }

    public long fePerTick() {
        EnergyConfig.TempestTier config = EnergyConfig.get().tempest(tier);
        return type == Type.RAINFALL ? config.rainfallCondenserFePerTick : config.ionSiphonFePerTick;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (FeatureGate.blocked(getFeatureKey(), level, player)) return (level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
        return InteractionResult.PASS;
    }

    @Override
    public void appendEnergyTooltip(Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable(type == Type.RAINFALL
                        ? "tooltip.voidminersremastered.energy.rainfall_condenser"
                        : "tooltip.voidminersremastered.energy.ion_siphon",
                EnergyUtil.format(fePerTick())).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.energy.tempest_slot").withStyle(ChatFormatting.GRAY));
    }
}
