package nadiendev.voidminersremastered.expansion.nanobot.multiblock;

import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.util.MiscUtil;
import net.minecraft.ChatFormatting;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Structure Builder support for the nanite beacons (the Structure Builder item only knows the miner/solar controllers,
 * so NanobotGameEvents intercepts the click and calls this). Same rules as the original builder:
 * creative places everything, survival takes blocks from the inventory and fills modifier slots with any
 * nanite modifier / null modifier found in the inventory.
 */
public final class NanobotStructureBuilder {
    private NanobotStructureBuilder() {}

    public static void build(Level level, BlockPos controllerPos, Player player, String structureKey) {
        List<List<List<BlockState>>> blocks = MiscUtil.structureMap.get(structureKey);
        if (blocks == null || blocks.isEmpty()) return;


        List<ItemStack> missing = new ArrayList<>();

        for (int layer = 0; layer < blocks.size(); layer++) {
            List<List<BlockState>> rows = blocks.get(layer);
            for (int row = 0; row < rows.size(); row++) {
                List<BlockState> columns = rows.get(row);
                for (int col = 0; col < columns.size(); col++) {
                    BlockState target = columns.get(col);
                    Block targetBlock = target.getBlock();
                    if (targetBlock == Blocks.AIR) continue;

                    BlockPos pos = controllerPos.offset(NanobotMultiblocks.cellOffset(blocks, layer, row, col));
                    BlockState current = level.getBlockState(pos);
                    boolean slot = targetBlock == ModBlocks.NULL_MOD.get();

                    if (current == target) continue;
                    if (slot && NanobotMultiblocks.isSlotBlock(current)) continue;

                    if (player.getAbilities().instabuild) {
                        if (current.isAir() || current.canBeReplaced()) level.setBlock(pos, target, Block.UPDATE_ALL);
                        continue;
                    }

                    if (!current.isAir() && !current.canBeReplaced()) {
                        message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.unable_to_place_multiblock.1").withStyle(ChatFormatting.RED));
                        message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.unable_to_place_multiblock.2").withStyle(ChatFormatting.YELLOW));
                        return;
                    }

                    BlockState toPlace = slot ? takeSlotBlock(player) : takeBlock(player, targetBlock) ? target : null;
                    if (toPlace != null) {
                        level.setBlock(pos, toPlace, Block.UPDATE_ALL);
                    } else {
                        addMissing(missing, targetBlock);
                    }
                }
            }
        }

        if (!missing.isEmpty()) {
            message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.missing_block_in_inventory").withStyle(ChatFormatting.RED));
            for (ItemStack stack : missing) {
                String name = Language.getInstance().getOrDefault(stack.getItem().getDescriptionId());
                if (name.contains("Null")) name = "Modifier";
                message(player, Component.literal(stack.getCount() + "x " + name).withStyle(ChatFormatting.YELLOW));
            }
        }
    }

    /** Player#displayClientMessage is gone in 26.1.2; the builder only runs server-side. */
    private static void message(Player player, Component component) {
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.sendSystemMessage(component, false);
    }

    private static boolean takeBlock(Player player, Block block) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.is(block.asItem())) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Takes any block accepted by a modifier slot (effect modifiers first, then the null modifier). */
    private static BlockState takeSlotBlock(Player player) {
        Inventory inventory = player.getInventory();
        int nullSlot = -1;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            Block block = Block.byItem(stack.getItem());
            if (block == Blocks.AIR || !NanobotMultiblocks.isSlotBlock(block.defaultBlockState())) continue;
            if (block == ModBlocks.NULL_MOD.get()) {
                if (nullSlot < 0) nullSlot = slot;
                continue;
            }
            stack.shrink(1);
            return block.defaultBlockState();
        }
        if (nullSlot >= 0) {
            inventory.getItem(nullSlot).shrink(1);
            return ModBlocks.NULL_MOD.get().defaultBlockState();
        }
        return null;
    }

    private static void addMissing(List<ItemStack> missing, Block block) {
        for (ItemStack stack : missing) {
            if (stack.is(block.asItem())) {
                stack.grow(1);
                return;
            }
        }
        missing.add(new ItemStack(block));
    }
}
