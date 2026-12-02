package nadiendev.voidminersremastered.expansion.energy.heat;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.common.FeatureGate;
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

/**
 * Coolant vent: goes in a modifier slot of any multiblock (miner, solar panel, energy machines).
 * Deliberately NOT a ModifierBlock. Counted by {@link HeatApi#coolingPower(List)}.
 */
public class CoolingBlock extends ColoredBlock {
    /** Cooling flavours, weakest first. */
    public enum Grade {
        HYDRO("hydro", "Hydro Coolant Vent", "Ventila Refrigerante Hidráulica", "#3F76E4"),
        FROST("frost", "Frost Coolant Vent", "Ventila Refrigerante de Escarcha", "#9AC0FF"),
        CRYO("cryo", "Cryo Coolant Vent", "Ventila Refrigerante Criogénica", "#74E0FF"),
        STASIS("stasis", "Stasis Coolant Vent", "Ventila Refrigerante de Estasis", "#C77DFF");

        public final String id;
        public final String nameEn;
        public final String nameEs;
        public final String color;

        Grade(String id, String nameEn, String nameEs, String color) {
            this.id = id;
            this.nameEn = nameEn;
            this.nameEs = nameEs;
            this.color = color;
        }

        public String blockId() {
            return id + "_coolant_vent";
        }

        public String featureKey() {
            return "cooling." + id;
        }
    }

    private final Grade grade;

    public CoolingBlock(Properties properties, Grade grade) {
        super(properties, ColorUtil.fromHex(grade.color));
        this.grade = grade;
    }

    public Grade getGrade() {
        return grade;
    }

    /** Cooling power of this block, 0 when its feature is disabled. */
    public int power() {
        if (!FeatureConfig.isEnabled(grade.featureKey())) return 0;
        Integer value = EnergyConfig.get().coolingPower.get(grade.id);
        return value == null ? 0 : Math.max(0, value);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (FeatureGate.blocked(grade.featureKey(), level, player)) return InteractionResult.sidedSuccess(level.isClientSide);
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voidminers.cooling.power", power()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.voidminers.cooling.slot").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
