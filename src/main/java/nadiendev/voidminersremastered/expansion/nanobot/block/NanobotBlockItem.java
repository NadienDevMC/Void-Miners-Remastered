package nadiendev.voidminersremastered.expansion.nanobot.block;

import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.item.ColoredBlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/**
 * Block item of the nanobot blocks. Block#appendHoverText no longer exists in 26.1.2, so the tooltip of the
 * beacon controllers and effect modifiers is added here (the core ColoredBlockItem only knows the core blocks).
 */
public class NanobotBlockItem extends ColoredBlockItem {
    public NanobotBlockItem(Block block, Properties properties, CustomColorUtil color) {
        super(block, properties, color);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag tooltipFlag) {
        if (getBlock() instanceof NanobotBeaconBlock beacon) {
            beacon.appendTooltip(tooltipAdder);
        } else if (getBlock() instanceof NanobotEffectModifierBlock modifier) {
            modifier.appendTooltip(tooltipAdder);
        }
        super.appendHoverText(stack, context, display, tooltipAdder, tooltipFlag);
    }
}
