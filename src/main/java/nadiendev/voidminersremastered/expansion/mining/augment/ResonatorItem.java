package nadiendev.voidminersremastered.expansion.mining.augment;

import nadiendev.voidminersremastered.expansion.mining.MiningConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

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
        Identifier targetId = Identifier.tryParse(settings.targetItem());
        return targetId == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(targetId);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        MiningConfig.ResonatorSettings settings = MiningConfig.get().resonator(id);
        if (settings != null) {
            // Item#getDescription() is gone in 26.1.2; build the component from the description id.
            Component targetName = Component.translatable(target().getDescriptionId());
            if (settings.guaranteed()) {
                tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.resonator.guaranteed", targetName).withStyle(ChatFormatting.GOLD));
            } else {
                tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.resonator.boost", targetName,
                        String.format("%.1f", settings.weightMultiplier())).withStyle(ChatFormatting.GOLD));
            }
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.resonator.charges", chargesPerItem()).withStyle(ChatFormatting.YELLOW));
        }
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.resonator.usage").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
