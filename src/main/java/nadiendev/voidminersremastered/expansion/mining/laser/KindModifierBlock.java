package nadiendev.voidminersremastered.expansion.mining.laser;

import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Kind modifier of the Void Resourceful Laser: placed in a modifier slot (it is in the miner_modifiers block tag)
 * or touching the controller, it adds the outputs of its recipe kind (Stone, Botanic or Mob Drops).
 */
public class KindModifierBlock extends ColoredBlock {
    private final MinerKind kind;

    public KindModifierBlock(Properties properties, CustomColorUtil color, MinerKind kind) {
        super(properties, color);
        this.kind = kind;
    }

    public MinerKind kind() {
        return kind;
    }

    /** Block#appendHoverText is gone in 26.1.2: called from ColoredBlockItem#appendHoverText. */
    public void appendKindTooltip(Consumer<Component> tooltipAdder) {
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.kind_desc." + kind.id).withStyle(ChatFormatting.GRAY));
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.mining.kind_modifier.usage").withStyle(ChatFormatting.DARK_AQUA));
    }
}
