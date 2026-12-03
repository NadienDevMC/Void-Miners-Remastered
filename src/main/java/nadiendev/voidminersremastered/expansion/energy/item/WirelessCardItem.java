package nadiendev.voidminersremastered.expansion.energy.item;

import nadiendev.voidminersremastered.expansion.energy.common.FeatureGate;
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

/** Upgrade card of the Void Battery wireless charging. Goes in the card slots of the battery GUI. */
public class WirelessCardItem extends Item {
    public enum Type {
        INFINITE_RANGE("infinite_range_card", "wireless.infinite_range_card"),
        DIMENSIONAL("dimensional_card", "wireless.dimensional_card");

        public final String id;
        public final String featureKey;

        Type(String id, String featureKey) {
            this.id = id;
            this.featureKey = featureKey;
        }
    }

    private final Type type;

    public WirelessCardItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (FeatureGate.blocked(type.featureKey, level, player)) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.energy.card." + type.id).withStyle(ChatFormatting.AQUA));
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.energy.card.usage").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
