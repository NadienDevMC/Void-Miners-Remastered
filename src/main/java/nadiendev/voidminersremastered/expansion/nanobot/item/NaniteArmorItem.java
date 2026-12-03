package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

import java.util.function.Consumer;

/**
 * Nanite Weave armor piece. It never breaks: while charged, every piece absorbs part of the incoming damage
 * and pays for it with FE (see NanobotGameEvents).
 */
public class NaniteArmorItem extends Item implements NaniteGear {
    public NaniteArmorItem(ArmorMaterial material, ArmorType type, Properties properties) {
        super(armorProperties(material, type, properties));
    }

    /**
     * Item.Properties#humanoidArmor would also give the piece a durability and a repair tag; the 1.21.1 armor had neither
     * (it never breaks), so only attributes, enchantability and the equippable component are applied.
     */
    private static Properties armorProperties(ArmorMaterial material, ArmorType type, Properties properties) {
        return properties
                .attributes(material.createAttributes(type))
                .enchantable(material.enchantmentValue())
                .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                        .setEquipSound(material.equipSound())
                        .setAsset(material.assetId())
                        .build());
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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        NanobotConfig cfg = NanobotConfig.get();
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_armor.absorb",
                Math.round(cfg.ARMOR_ABSORB_PER_PIECE * 100), cfg.ARMOR_ENERGY_PER_DAMAGE).withStyle(ChatFormatting.LIGHT_PURPLE));
        NaniteGear.appendEnergyTooltip(stack, tooltipAdder);
        if (!FeatureConfig.isEnabled(featureKey())) {
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
