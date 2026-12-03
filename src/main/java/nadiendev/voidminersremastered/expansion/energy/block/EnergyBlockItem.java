package nadiendev.voidminersremastered.expansion.energy.block;

import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.item.ColoredBlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** Block item of the energy module: coloured name (like every mod block item) plus the tooltip of its block. */
public class EnergyBlockItem extends ColoredBlockItem {
    public EnergyBlockItem(Block block, Properties properties, CustomColorUtil color) {
        super(block, properties, color);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag tooltipFlag) {
        if (getBlock() instanceof EnergyTooltipBlock tooltipBlock) {
            tooltipBlock.appendEnergyTooltip(tooltipAdder);
        }
        super.appendHoverText(stack, context, display, tooltipAdder, tooltipFlag);
    }
}
