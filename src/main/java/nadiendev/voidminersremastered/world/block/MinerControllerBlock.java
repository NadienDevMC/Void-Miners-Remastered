package nadiendev.voidminersremastered.world.block;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.MiningHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.TooltipFlag;
import nadiendev.voidminersremastered.config.MinerConfigLoader;
import nadiendev.voidminersremastered.init.ModDataComponents;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.util.ColorUtil;
import nadiendev.voidminersremastered.world.block.entity.MinerControllerBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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

import java.util.List;

public class MinerControllerBlock extends ColoredBlock implements EntityBlock {
    protected final ResourceLocation structure;
    protected final String name;

    public MinerControllerBlock(Properties pProperties, ResourceLocation structure, String name, ColorUtil color) {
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
    public MinerConfigLoader.ControllerConfig controllerConfig() {
        return MinerConfigLoader.getInstance().getControllerConfig(name);
    }

    @Override
    protected void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMoving) {
        if (pState.getBlock() != pNewState.getBlock()) {
            BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
            if (blockEntity instanceof MinerControllerBE controllerBE) {
                controllerBE.drops();
            }
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pMoving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new MinerControllerBE(blockPos, blockState);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, BlockHitResult pHitResult) {
        MinerControllerBE blockEntity = pLevel.getBlockEntity(pPos) instanceof MinerControllerBE be ? be : null;

        if (pLevel.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!FeatureConfig.isEnabled(featureKey())) {
            pPlayer.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }

        if (pPlayer.isCrouching()) {
            if (blockEntity != null && !blockEntity.foundStructure) {
                blockEntity.updateShowStructure();
            } else if (blockEntity != null) {
                Direction side = blockEntity.toggleExportSide(pHitResult.getDirection());
                pPlayer.displayClientMessage(side == null
                        ? Component.translatable("client_message.voidminers.export.disabled")
                        : Component.translatable("client_message.voidminers.export.enabled",
                                Component.translatable("tooltip.voidminers.controller.export.side." + side.getName())), true);
            }
            return InteractionResult.CONSUME;
        }

        if (blockEntity != null) {
            for (Component component : blockEntity.getInteractionTooltip()) {
                pPlayer.displayClientMessage(component, false);
            }
        }

        return InteractionResult.CONSUME;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack pStack, BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHitResult) {
        MinerControllerBE blockEntity = pLevel.getBlockEntity(pPos) instanceof MinerControllerBE be ? be : null;

        // Yield Oracle and Void Resonators (mining expansion).
        ItemInteractionResult expansion = MiningHooks.useItemOnMiner(pStack, pLevel, pPlayer, pHand, blockEntity, featureKey());
        if (expansion != null) {
            return expansion;
        }

        if (pLevel.isClientSide) {
            return ItemInteractionResult.sidedSuccess(pLevel.isClientSide());
        }

        if (!FeatureConfig.isEnabled(featureKey())) {
            pPlayer.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.CONSUME;
        }

        if (pStack.is(ModItems.FACE_CONFIGURATOR.get()) && blockEntity != null) {
            Direction side = blockEntity.toggleExportSide(pHitResult.getDirection());
            pPlayer.displayClientMessage(side == null
                    ? Component.translatable("client_message.voidminers.export.disabled")
                    : Component.translatable("client_message.voidminers.export.enabled",
                            Component.translatable("tooltip.voidminers.controller.export.side." + side.getName())), true);
            return ItemInteractionResult.CONSUME;
        }

        if (pStack.getItem().components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get()) != null && blockEntity != null) {
            handleUpgrade(blockEntity, pPlayer, pStack, pHand, pLevel, pState, pPos);
            return ItemInteractionResult.CONSUME;
        }

        return super.useItemOn(pStack, pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    private void handleUpgrade(MinerControllerBE blockEntity, Player pPlayer, ItemStack pStack, InteractionHand pHand, Level pLevel, BlockState pState, BlockPos pPos) {
        Item currentUpgradeItem = blockEntity.getUpgradeItem();
        Item newUpgradeItem = pStack.getItem();

        if (currentUpgradeItem == newUpgradeItem) {
            pPlayer.displayClientMessage(Component.translatable("client_message.voidminers.upgrades.upgrade_already_applied"), true);
            return;
        }

        int newAddedSlots = 0;

        if (newUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get()) != null) {
            newAddedSlots = newUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get());
        } else {
            return;
        }

        if (currentUpgradeItem != Items.AIR) {
            int currentAddedSlots = currentUpgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get());

            if (currentAddedSlots > newAddedSlots) {
                pPlayer.displayClientMessage(Component.translatable("client_message.voidminers.upgrades.max_storage.upgrade_already_applied_is_higher_tier"), true);
                return;
            }
        }

        blockEntity.setUpgradeItem(newUpgradeItem);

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

        pPlayer.displayClientMessage(Component.translatable("client_message.voidminers.upgrades.max_storage.upgrade_applied", newAddedSlots), true);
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

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        MinerConfigLoader.ControllerConfig config = controllerConfig();

        tooltipComponents.add(Component.literal(String.format("Energy Per Tick: %s", formatEnergy(config.energyConsumptionPerTick()))).withStyle(ChatFormatting.YELLOW));
        tooltipComponents.add(Component.literal(String.format("Duration: %s tick", config.duration())).withStyle(ChatFormatting.GREEN));
        tooltipComponents.add(Component.literal(String.format("Energy Capacity: %s", formatEnergy(config.energyStorage()))).withStyle(ChatFormatting.GOLD));

        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }

    public static String formatEnergy(long value) {
        if (value < 1000) {
            return value + " FE";
        }

        String[] units = {"FE", "KFE", "MFE", "GFE", "TFE"};
        double scaled = value;
        int unitIndex = 0;

        while (scaled >= 1000.0 && unitIndex < units.length - 1) {
            scaled /= 1000.0;
            unitIndex++;
        }

        double rounded = Math.round(scaled * 100.0) / 100.0;
        if (rounded >= 1000.0 && unitIndex < units.length - 1) {
            scaled = rounded / 1000.0;
            unitIndex++;
        } else {
            scaled = rounded;
        }

        return String.format("%.2f %s", scaled, units[unitIndex]);
    }
}
