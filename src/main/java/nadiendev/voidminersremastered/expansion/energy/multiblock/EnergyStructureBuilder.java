package nadiendev.voidminersremastered.expansion.energy.multiblock;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Structure Builder support for the energy multiblocks (the shared StructureBuilderItem only knows the miner/solar
 * controllers, so the controller block calls this when it is right-clicked with the Structure Builder).
 * Creative: places everything. Survival: takes the blocks from the inventory (lava from lava buckets).
 */
public final class EnergyStructureBuilder {
    private EnergyStructureBuilder() {}

    public static void build(Level level, BlockPos controller, Player player, EnergyStructure structure, Rotation rotation) {
        if (!FeatureConfig.isEnabled("structure_builder")) {
            EnergyUtil.message(player, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
            return;
        }

        boolean creative = player.getAbilities().instabuild;
        boolean blocked = false;
        Map<Character, Integer> missing = new LinkedHashMap<>();

        // solid blocks first, lava last (so it never flows out of an unfinished shell)
        List<EnergyStructure.Part> ordered = new ArrayList<>(structure.parts());
        ordered.sort(Comparator.comparing(part -> part.key() == EnergyStructure.LAVA));

        for (EnergyStructure.Part part : ordered) {
            char key = part.key();
            if (key == EnergyStructure.CONTROLLER) continue;

            BlockPos target = controller.offset(part.offset().rotate(rotation));
            BlockState current = level.getBlockState(target);
            if (structure.accepts(key, current)) continue;

            if (!current.isAir() && !current.canBeReplaced()) {
                blocked = true;
                continue;
            }

            if (creative) {
                level.setBlock(target, structure.stateFor(key), Block.UPDATE_ALL);
                continue;
            }

            if (!placeFromInventory(level, target, player, structure, key)) {
                missing.merge(key, 1, Integer::sum);
            }
        }

        if (blocked) {
            EnergyUtil.message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.unable_to_place_multiblock.1").withStyle(ChatFormatting.RED), false);
            EnergyUtil.message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.unable_to_place_multiblock.2").withStyle(ChatFormatting.YELLOW), false);
        }
        if (!missing.isEmpty()) {
            EnergyUtil.message(player, Component.translatable("tooltip.voidminersremastered.structure_builder.missing_block_in_inventory").withStyle(ChatFormatting.RED), false);
            missing.forEach((key, count) -> EnergyUtil.message(player, 
                    Component.literal(count + "x ").withStyle(ChatFormatting.YELLOW)
                            .append(structure.displayName(key).copy().withStyle(ChatFormatting.YELLOW)), false));
        }
    }

    private static boolean placeFromInventory(Level level, BlockPos target, Player player, EnergyStructure structure, char key) {
        Inventory inventory = player.getInventory();

        if (key == EnergyStructure.LAVA) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.is(Items.LAVA_BUCKET)) {
                    inventory.setItem(slot, new ItemStack(Items.BUCKET));
                    level.setBlock(target, structure.stateFor(key), Block.UPDATE_ALL);
                    return true;
                }
            }
            return false;
        }

        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) continue;
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (!structure.accepts(key, state)) continue;
            stack.shrink(1);
            level.setBlock(target, state, Block.UPDATE_ALL);
            return true;
        }
        return false;
    }
}
