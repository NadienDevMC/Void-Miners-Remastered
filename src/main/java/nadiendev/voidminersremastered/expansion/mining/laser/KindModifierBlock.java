package nadiendev.voidminersremastered.expansion.mining.laser;

import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Kind modifier of the Void Resourceful Laser: placed in a modifier slot (it is in the miner_modifiers block tag)
 * or touching the controller, it adds the outputs of its recipe kind (Stone, Botanic or Mob Drops).
 */
public class KindModifierBlock extends ColoredBlock {
    private final MinerKind kind;

    public KindModifierBlock(Properties properties, ColorUtil color, MinerKind kind) {
        super(properties, color);
        this.kind = kind;
    }

    public MinerKind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voidminers.mining.kind_desc." + kind.id).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.voidminers.mining.kind_modifier.usage").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
