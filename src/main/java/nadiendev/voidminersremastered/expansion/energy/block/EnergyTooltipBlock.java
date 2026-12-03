package nadiendev.voidminersremastered.expansion.energy.block;

import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Blocks of the energy module that add lines to the tooltip of their item. 26.1.2 has no Block#appendHoverText,
 * so {@code EnergyBlockItem} forwards the item tooltip to this method.
 */
public interface EnergyTooltipBlock {
    void appendEnergyTooltip(Consumer<Component> tooltip);
}
