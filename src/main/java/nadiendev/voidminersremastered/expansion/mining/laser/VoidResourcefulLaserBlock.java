package nadiendev.voidminersremastered.expansion.mining.laser;

import nadiendev.voidminersremastered.config.MinerConfigLoader;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningConfig;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.MinerControllerBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Controller of a Void Resourceful Laser: same multiblock as the Void Miner of its tier; kind modifiers pick what it mines. */
public class VoidResourcefulLaserBlock extends MinerControllerBlock {
    public VoidResourcefulLaserBlock(Properties properties, ResourceLocation structure, String tier, ColorUtil color) {
        super(properties, structure, tier, color);
    }

    @Override
    public MinerKind kind() {
        return MinerKind.LASER;
    }

    @Override
    public MinerConfigLoader.ControllerConfig controllerConfig() {
        return MiningConfig.get().laserConfig(name);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VoidResourcefulLaserBE(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voidminers.mining.kind_desc.laser").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
