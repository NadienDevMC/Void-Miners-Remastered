package nadiendev.voidminersremastered.expansion.mining.augment;

import nadiendev.voidminersremastered.expansion.mining.MiningConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Void Resonator: a consumable catalyst. Right-click a miner controller to load it; every miner cycle uses
 * one charge and forces (or strongly favours) its target output. Settings in voidminers-mining.json5 (RESONATORS).
 */
public class ResonatorItem extends Item {
    private final String id;

    public ResonatorItem(Properties properties, String id) {
        super(properties);
        this.id = id;
    }

    public String resonatorId() {
        return id;
    }

    public String featureKey() {
        return "catalysts." + id;
    }

    public int chargesPerItem() {
        MiningConfig.ResonatorSettings settings = MiningConfig.get().resonator(id);
        return settings == null ? 0 : Math.max(1, settings.chargesPerItem());
    }

    public Item target() {
        MiningConfig.ResonatorSettings settings = MiningConfig.get().resonator(id);
        if (settings == null) return Items.AIR;
        ResourceLocation targetId = ResourceLocation.tryParse(settings.targetItem());
        return targetId == null ? Items.AIR : BuiltInRegistries.ITEM.get(targetId);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        MiningConfig.ResonatorSettings settings = MiningConfig.get().resonator(id);
        if (settings != null) {
            Component targetName = target().getDescription();
            if (settings.guaranteed()) {
                tooltip.add(Component.translatable("tooltip.voidminers.mining.resonator.guaranteed", targetName).withStyle(ChatFormatting.GOLD));
            } else {
                tooltip.add(Component.translatable("tooltip.voidminers.mining.resonator.boost", targetName,
                        String.format("%.1f", settings.weightMultiplier())).withStyle(ChatFormatting.GOLD));
            }
            tooltip.add(Component.translatable("tooltip.voidminers.mining.resonator.charges", chargesPerItem()).withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable("tooltip.voidminers.mining.resonator.usage").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
