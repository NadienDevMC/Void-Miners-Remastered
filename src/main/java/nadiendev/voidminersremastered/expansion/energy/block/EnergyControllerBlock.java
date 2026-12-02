package nadiendev.voidminersremastered.expansion.energy.block;

import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.entity.EnergyMultiblockBE;
import nadiendev.voidminersremastered.expansion.energy.block.entity.TempestCollectorBE;
import nadiendev.voidminersremastered.expansion.energy.block.entity.VoidReservoirBE;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.common.FeatureGate;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructure;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructureBuilder;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.ColoredBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import nadiendev.voidminersremastered.expansion.energy.menu.VoidBatteryMenu;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Controller of a tiered energy multiblock (Tempest Collector, Void Battery).
 * TODO: the Tempest Collector will later get its own model (turbine dynamo); for now it uses the solar panel model.
 */
public class EnergyControllerBlock extends ColoredBlock implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final MachineKind kind;
    private final String tier;

    public EnergyControllerBlock(Properties properties, MachineKind kind, String tier) {
        super(properties, ColorUtil.getColorForCrystal(tier));
        this.kind = kind;
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Placed facing the player: FACING is the outward direction of the face the controller sits in. */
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


    public MachineKind getKind() {
        return kind;
    }

    public String getTier() {
        return tier;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case TEMPEST_COLLECTOR -> new TempestCollectorBE(pos, state);
            case VOID_RESERVOIR -> new VoidReservoirBE(pos, state);
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof EnergyMultiblockBE machine) machine.serverTick();
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean builder = stack.is(ModItems.STRUCTURE_BUILDER.get());
        boolean configurator = stack.is(ModItems.FACE_CONFIGURATOR.get());
        if (!builder && !configurator) return super.useItemOn(stack, state, level, pos, player, hand, hit);

        if (level.isClientSide) return ItemInteractionResult.sidedSuccess(true);
        if (FeatureGate.blocked(kind.featureKey(tier), level, player)) return ItemInteractionResult.CONSUME;
        if (!(level.getBlockEntity(pos) instanceof EnergyMultiblockBE machine)) return ItemInteractionResult.CONSUME;

        if (builder) {
            EnergyStructure structure = machine.structure();
            if (structure != null) EnergyStructureBuilder.build(level, pos, player, structure, machine.structureRotation());
            machine.checkStructure();
        } else {
            machine.configureFace(hit.getDirection(), player);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (FeatureGate.blocked(kind.featureKey(tier), level, player)) return InteractionResult.CONSUME;
        if (!(level.getBlockEntity(pos) instanceof EnergyMultiblockBE machine)) return InteractionResult.CONSUME;

        if (player.isShiftKeyDown()) {
            if (!machine.foundStructure) {
                machine.toggleShowStructure();
                player.displayClientMessage(Component.translatable(machine.showStructure
                        ? "client_message.voidminers.energy.guide_on"
                        : "client_message.voidminers.energy.guide_off"), true);
            } else {
                machine.configureFace(hit.getDirection(), player);
            }
            return InteractionResult.CONSUME;
        }

        if (machine instanceof VoidReservoirBE battery && machine.foundStructure && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> new VoidBatteryMenu(id, inventory, battery),
                    Component.translatable(getDescriptionId()).withColor(getColor().getTextColor().getValue())), pos);
            return InteractionResult.CONSUME;
        }

        for (Component line : machine.getInteractionTooltip()) {
            player.displayClientMessage(line, false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof VoidReservoirBE battery) {
            battery.onBroken();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EnergyConfig config = EnergyConfig.get();
        switch (kind) {
            case TEMPEST_COLLECTOR -> {
                EnergyConfig.TempestTier t = config.tempest(tier);
                tooltip.add(Component.translatable("tooltip.voidminers.energy.hover.per_strike", EnergyUtil.format(t.energyPerStrike)).withStyle(ChatFormatting.YELLOW));
                tooltip.add(Component.translatable("tooltip.voidminers.energy.hover.capacity", EnergyUtil.format(t.capacity)).withStyle(ChatFormatting.GOLD));
            }
            case VOID_RESERVOIR -> {
                EnergyConfig.ReservoirTier t = config.reservoir(tier);
                tooltip.add(Component.translatable("tooltip.voidminers.energy.hover.capacity", EnergyUtil.format(t.capacity)).withStyle(ChatFormatting.GOLD));
                tooltip.add(Component.translatable("tooltip.voidminers.energy.hover.transfer", EnergyUtil.format(t.maxTransferPerTick)).withStyle(ChatFormatting.YELLOW));
            }
        }
        tooltip.add(Component.translatable("tooltip.voidminers.energy.hover." + kind.id).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
