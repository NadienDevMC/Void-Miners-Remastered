package nadiendev.voidminersremastered.world.block;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.config.MinerConfigLoader;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningHooks;
import nadiendev.voidminersremastered.init.ModDataComponents;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.util.EnergyFormatUtil;
import nadiendev.voidminersremastered.util.CustomColorUtil;
import nadiendev.voidminersremastered.world.block.entity.MinerControllerBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public class MinerControllerBlock extends ColoredBlock implements EntityBlock {
    protected final Identifier structure;
    protected final String name;

    public MinerControllerBlock(Properties pProperties, Identifier structure, String name, CustomColorUtil color) {
        super(pProperties, color);
        this.structure = structure;
        this.name = name;
    }

    /** Miner family of this controller (the original Void Miner is ORE). */
    public MinerKind kind() {
        return MinerKind.ORE;
    }

    /** Tier name (crystal set name). */
    public String tierName() {
        return name;
    }

    /** On/off switch of this controller in voidminers-features.json5. */
    public String featureKey() {
        return kind().featureKey(name);
    }

    /** Energy / duration / consumption of this controller. */
    public MinerConfigLoader.Config controllerConfig() {
        return MinerConfigLoader.getInstance().getConfig(name);
    }

    // 26.1.2 replaced onRemove with affectNeighborsAfterRemoval, which only fires when the block
    // actually changed, so the old pState/pNewState comparison is no longer needed.
    @Override
    protected void affectNeighborsAfterRemoval(BlockState pState, ServerLevel pLevel, BlockPos pPos, boolean pMovedByPiston) {
        BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
        if (blockEntity instanceof MinerControllerBE controllerBE) {
            controllerBE.drops();
        }

        super.affectNeighborsAfterRemoval(pState, pLevel, pPos, pMovedByPiston);
    }

    /**
     * Player#displayClientMessage is gone in 26.1.2; the overlay flag now lives on
     * ServerPlayer#sendSystemMessage. These calls always run server-side.
     */
    private static void message(Player player, Component component, boolean actionBar) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(component, actionBar);
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new MinerControllerBE(blockPos, blockState);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, BlockHitResult pHitResult) {
        MinerControllerBE blockEntity = pLevel.getBlockEntity(pPos) instanceof MinerControllerBE be ? be : null;

        if (pLevel.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!FeatureConfig.isEnabled(featureKey())) {
            message(pPlayer, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        if (pPlayer.isCrouching()) {
            if (blockEntity != null && !blockEntity.foundStructure) {
                blockEntity.updateShowStructure();
            } else if (blockEntity != null) {
                Direction side = blockEntity.toggleExportSide(pHitResult.getDirection());
                message(pPlayer, side == null
                        ? Component.translatable("client_message.voidminersremastered.export.disabled")
                        : Component.translatable("client_message.voidminersremastered.export.enabled",
                                Component.translatable("tooltip.voidminersremastered.controller.export.side." + side.getName())), true);
            }
            return InteractionResult.CONSUME;
        }

        if (blockEntity != null) {
            for (Component component : blockEntity.getInteractionTooltip()) {
                message(pPlayer, component, false);
            }
        }

        return InteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHitResult) {
        MinerControllerBE blockEntity = pLevel.getBlockEntity(pPos) instanceof MinerControllerBE be ? be : null;

        // Yield Oracle and Void Resonators (mining expansion).
        InteractionResult expansion = MiningHooks.useItemOnMiner(pStack, pLevel, pPlayer, pHand, blockEntity, featureKey());
        if (expansion != null) {
            return expansion;
        }

        if (pLevel.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!FeatureConfig.isEnabled(featureKey())) {
            message(pPlayer, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        if (pStack.is(ModItems.FACE_CONFIGURATOR.get()) && blockEntity != null) {
            Direction side = blockEntity.toggleExportSide(pHitResult.getDirection());
            message(pPlayer, side == null
                    ? Component.translatable("client_message.voidminersremastered.export.disabled")
                    : Component.translatable("client_message.voidminersremastered.export.enabled",
                            Component.translatable("tooltip.voidminersremastered.controller.export.side." + side.getName())), true);
            return InteractionResult.CONSUME;
        }

        if(pStack.getItem().components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get()) != null && blockEntity != null) {
            handleUpgrade(blockEntity, pPlayer, pStack, pHand, pLevel, pState, pPos);
            return InteractionResult.CONSUME;
        }

        return super.useItemOn(pStack, pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    private void handleUpgrade(MinerControllerBE blockEntity, Player pPlayer, ItemStack pStack, InteractionHand pHand, Level pLevel, BlockState pState, BlockPos pPos) {
        Item currentUpgradeItem = blockEntity.getUpgradeItem();
        Item newUpgradeItem = pStack.getItem();

        if (currentUpgradeItem == newUpgradeItem) {
            message(pPlayer, Component.translatable("client_message.voidminersremastered.max_storage_upgrades.upgrade_already_applied"), true);
            return;
        }

        int newAddedSlots = 0;

        if(newUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get()) != null) {
            newAddedSlots = newUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get());
        } else {
            return;
        }

        if(currentUpgradeItem != Items.AIR) {
            int currentAddedSlots = currentUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get());

            if (currentAddedSlots > newAddedSlots) {
                message(pPlayer, Component.translatable("client_message.voidminersremastered.max_storage_upgrades.upgrade_already_applied_is_higher_tier"), true);
                return;
            }
        }

        blockEntity.setAppliedUpgradeItem(newUpgradeItem);

        if (!pPlayer.getAbilities().instabuild) {
            pStack.shrink(1);
            pPlayer.setItemInHand(pHand, pStack);
        }

        if (!(currentUpgradeItem == Items.AIR)) {
            boolean added = pPlayer.getInventory().add(new ItemStack(currentUpgradeItem));
            if (!added) {
                ItemEntity drop = new ItemEntity(pLevel, pPlayer.getX(), pPlayer.getY(), pPlayer.getZ(), new ItemStack(currentUpgradeItem));
                pLevel.addFreshEntity(drop);
            }
        }

        if (blockEntity.getLevel() != null) {
            blockEntity.getLevel().sendBlockUpdated(pPos, pState, pState, 3);
        }

        message(pPlayer, Component.translatable("client_message.voidminersremastered.max_storage_upgrades.upgrade_applied", newAddedSlots), true);
    }

    public void appendControllerTooltip(Consumer<Component> tooltipAdder) {
        MinerConfigLoader.Config config = controllerConfig();

        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.controller.item.energy_per_tick", EnergyFormatUtil.format(config.energyConsumptionPerTick())).withStyle(ChatFormatting.YELLOW));
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.controller.item.duration", config.duration()).withStyle(ChatFormatting.GREEN));
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.controller.item.energy_capacity", EnergyFormatUtil.format(config.energyStorage())).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);

        MinerControllerBE controller = pLevel.getBlockEntity(pPos) instanceof MinerControllerBE be ? be : null;
        if (controller == null) {
            controller = this.newBlockEntity(pPos, pState) instanceof MinerControllerBE be ? be : null;
        }

        if (controller != null) {
            controller.setup(structure, name);
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide()) {
            return null;
        }

        return ((level, blockPos, blockState, be) -> {
            if (be instanceof MinerControllerBE controllerBE) {
                controllerBE.tick(pLevel, blockPos, blockState, structure, name);
            }
        });
    }
}