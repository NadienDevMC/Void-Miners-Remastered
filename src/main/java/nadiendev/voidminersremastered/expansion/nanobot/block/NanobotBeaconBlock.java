package nadiendev.voidminersremastered.expansion.nanobot.block;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Controller of the Nanite Spire (area beacon, {@code personal = false}) and of the Nanite Tether
 * (personal beacon, {@code personal = true}).
 */
public class NanobotBeaconBlock extends ColoredBlock implements EntityBlock {
    /** Direction the front of the controller points to; the structure extends behind it. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public final String tier;
    public final boolean personal;

    public NanobotBeaconBlock(Properties properties, String tier, boolean personal, ColorUtil color) {
        super(properties, color);
        this.tier = tier;
        this.personal = personal;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public String featureKey() {
        return (personal ? "nanobot_beacon_personal." : "nanobot_beacon_area.") + tier;
    }

    /** Machine id for HeatApi and structure ids. */
    public String machineId() {
        return personal ? "nanobot_tether" : "nanobot_spire";
    }

    public ResourceLocation structureId() {
        return ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, machineId() + "_" + tier);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new NanobotBeaconBE(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof NanobotBeaconBE beacon) beacon.serverTick();
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (!FeatureConfig.isEnabled(featureKey())) {
            player.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        if (!(level.getBlockEntity(pos) instanceof NanobotBeaconBE beacon)) return InteractionResult.CONSUME;

        if (player.isCrouching()) {
            if (!beacon.foundStructure) beacon.toggleShowStructure();
            return InteractionResult.CONSUME;
        }

        for (Component line : beacon.getInteractionTooltip()) {
            player.displayClientMessage(line, false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player && level.getBlockEntity(pos) instanceof NanobotBeaconBE beacon) {
            beacon.setOwner(player.getUUID(), player.getGameProfile().getName());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NanobotConfig cfg = NanobotConfig.get();
        NanobotConfig.BeaconTierConfig tierConfig = personal ? cfg.tether(tier) : cfg.spire(tier);
        int base = personal ? cfg.TETHER_BASE_CONSUMPTION : cfg.SPIRE_BASE_CONSUMPTION;

        if (personal) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_tether.description").withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_tether.chunk_loaded").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_tether.charging").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_spire.description").withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_spire.radius", tierConfig.radius()).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.max_level", tierConfig.maxEffectLevel()).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.consumption", base, cfg.CONSUMPTION_PER_MODIFIER).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.capacity", String.format("%,d", tierConfig.energyCapacity())).withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
