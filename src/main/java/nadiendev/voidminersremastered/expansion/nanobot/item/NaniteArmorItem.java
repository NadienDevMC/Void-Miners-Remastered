package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Nanite Weave armor piece. It never breaks: while charged, every piece absorbs part of the incoming damage
 * and pays for it with FE (see NanobotGearEvents).
 */
public class NaniteArmorItem extends ArmorItem implements NaniteGear {
    public NaniteArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public int baseCapacity() {
        return NanobotConfig.get().ARMOR_ENERGY_CAPACITY;
    }

    @Override
    public String featureKey() {
        return "nanobot_gear.armor";
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return NaniteGear.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NanobotConfig cfg = NanobotConfig.get();
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_armor.absorb",
                Math.round(cfg.ARMOR_ABSORB_PER_PIECE * 100), cfg.ARMOR_ENERGY_PER_DAMAGE).withStyle(ChatFormatting.LIGHT_PURPLE));
        NaniteGear.appendEnergyTooltip(stack, tooltip);
        if (!FeatureConfig.isEnabled(featureKey())) {
            tooltip.add(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
