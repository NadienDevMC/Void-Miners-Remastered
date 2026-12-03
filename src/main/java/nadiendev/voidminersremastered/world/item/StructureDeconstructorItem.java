package nadiendev.voidminersremastered.world.item;

import nadiendev.voidminersremastered.config.ToolsConfigLoader;
import nadiendev.voidminersremastered.world.block.entity.StructureDeconstructable;
import net.minecraft.util.Prediction;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Counterpart of the Structure Builder: sneak + right-click a controller to take its whole structure apart. */
public class StructureDeconstructorItem extends Item {
    private static final int COOLDOWN_TICKS = 10;

    public StructureDeconstructorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof StructureDeconstructable)) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel) use(serverLevel, context.getClickedPos(), player);
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    /** Player#displayClientMessage is gone in 26.1.2; this item only runs server-side. */
    private static void message(Player player, Component component, boolean actionBar) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(component, actionBar);
        }
    }

    /** Server side entry point, shared by useOn and the right-click event. */
    public void use(ServerLevel level, BlockPos controllerPos, Player player) {
        if (!(level.getBlockEntity(controllerPos) instanceof StructureDeconstructable controller)) return;
        if (player.getCooldowns().isOnCooldown(new ItemStack(this))) return;

        Set<BlockPos> positions = new LinkedHashSet<>(controller.structurePositions());
        positions.remove(controllerPos);
        positions.removeIf(pos -> level.getBlockState(pos).isAir());

        if (positions.isEmpty()) {
            message(player, Component.translatable("message.voidminersremastered.deconstructor.no_structure").withStyle(ChatFormatting.RED), false);
            return;
        }

        int max = ToolsConfigLoader.getInstance().maxBlocksPerUse();
        if (positions.size() > max) {
            message(player, Component.translatable("message.voidminersremastered.deconstructor.too_big", positions.size(), max).withStyle(ChatFormatting.RED), false);
            return;
        }

        if (!player.isShiftKeyDown()) {
            message(player, Component.translatable("message.voidminersremastered.deconstructor.preview", positions.size()).withStyle(ChatFormatting.YELLOW), false);
            message(player, Component.translatable("message.voidminersremastered.deconstructor.hint").withStyle(ChatFormatting.GRAY), false);
            return;
        }

        player.getCooldowns().addCooldown(new ItemStack(this), COOLDOWN_TICKS);
        int removed = dismantle(level, controllerPos, positions, player);

        if (removed > 0) {
            level.playSound(null, controllerPos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8f, 0.8f);
        }
        message(player, Component.translatable("message.voidminersremastered.deconstructor.done", removed, positions.size()).withStyle(ChatFormatting.GREEN), false);
    }

    private static int dismantle(ServerLevel level, BlockPos controllerPos, Set<BlockPos> positions, Player player) {
        ServerPlayer serverPlayer = player instanceof ServerPlayer sp ? sp : null;
        boolean creative = player.getAbilities().instabuild;
        int removed = 0;
        int step = Math.max(1, positions.size() / 24);
        int index = 0;

        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(level, pos) < 0) continue;
            if (!level.mayInteract(player, pos)) continue;
            if (serverPlayer != null && serverPlayer.blockActionRestricted(level, pos, serverPlayer.gameMode.getGameModeForPlayer())) continue;

            BreakBlockEvent event = new BreakBlockEvent(level, pos, state, player);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) continue;

            if (!creative) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                List<ItemStack> drops = Block.getDrops(state, level, pos, blockEntity, player, ItemStack.EMPTY);
                if (drops.isEmpty()) {
                    // blocks that drop nothing without silk touch (glass...) still give themselves back
                    ItemStack self = new ItemStack(state.getBlock());
                    if (!self.isEmpty()) drops = List.of(self);
                }
                for (ItemStack drop : drops) {
                    if (!drop.isEmpty()) player.getInventory().placeItemBackInInventory(drop.copy(), Prediction.PREDICTED);
                }
            }

            // removing (not destroying) keeps the drops under our control; containers still spill their contents
            level.removeBlock(pos, false);
            removed++;

            if (index++ % step == 0) {
                level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.25, 0.25, 0.25, 0.01);
            }
        }
        level.sendParticles(ParticleTypes.CLOUD, controllerPos.getX() + 0.5, controllerPos.getY() + 1.0, controllerPos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
        return removed;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltipAdder, TooltipFlag tooltipFlag) {
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.structure_deconstructor.instructions").withStyle(ChatFormatting.LIGHT_PURPLE));
        super.appendHoverText(stack, context, display, tooltipAdder, tooltipFlag);
    }
}
