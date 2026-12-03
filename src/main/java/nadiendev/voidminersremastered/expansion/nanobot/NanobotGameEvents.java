package nadiendev.voidminersremastered.expansion.nanobot;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteArmorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteExcavatorItem;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteGear;
import nadiendev.voidminersremastered.expansion.nanobot.multiblock.NanobotStructureBuilder;
import nadiendev.voidminersremastered.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/** Game-bus events of the nanobot module: beacon effects, armor absorption, area mining, structure builder support. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class NanobotGameEvents {
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** True while the excavator is breaking the extra blocks (stops recursion). */
    private static boolean areaBreaking = false;

    private NanobotGameEvents() {}

    // ------------------------------------------------------------ beacon effects

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int interval = Math.max(1, NanobotConfig.get().EFFECT_REFRESH_INTERVAL);
        if (player.tickCount % interval != 0) return;
        NanobotEffectHandler.refresh(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) NanobotEffectHandler.cleanup(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        NanobotBeaconRegistry.clear();
        NanobotEffectHandler.clearAll();
    }

    // ------------------------------------------------------------ armor

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getAmount() <= 0) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (!FeatureConfig.isEnabled("nanobot_gear.armor")) return;

        NanobotConfig cfg = NanobotConfig.get();
        float amount = event.getAmount();
        float absorbed = 0f;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof NaniteArmorItem)) continue;

            float share = amount * cfg.ARMOR_ABSORB_PER_PIECE;
            int cost = (int) Math.ceil(share * cfg.ARMOR_ENERGY_PER_DAMAGE);
            if (NaniteGear.consume(stack, cost)) {
                absorbed += share;
            } else {
                // partial absorption with the energy that is left
                int energy = NaniteGear.energy(stack);
                if (energy > 0 && cfg.ARMOR_ENERGY_PER_DAMAGE > 0) {
                    absorbed += energy / (float) cfg.ARMOR_ENERGY_PER_DAMAGE;
                    NaniteGear.setEnergy(stack, 0);
                }
            }
        }
        if (absorbed > 0) {
            event.setAmount(Math.max(0f, amount - Math.min(amount, absorbed)));
        }
    }

    // ------------------------------------------------------------ excavator area mining

    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        if (areaBreaking) return;
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof NaniteExcavatorItem tool)) return;
        if (player.isShiftKeyDown() || !tool.isPowered(stack)) return;

        int radius = tool.areaRadius(stack);
        if (radius <= 0) return;

        Level level = player.level();
        BlockPos origin = event.getPos();
        BlockState originState = event.getState();
        float originHardness = originState.getDestroySpeed(level, origin);

        BlockHitResult hit = Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        Direction face = hit.getType() == HitResult.Type.BLOCK ? hit.getDirection() : Direction.UP;

        List<BlockPos> targets = new ArrayList<>();
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;
                BlockPos pos = switch (face.getAxis()) {
                    case X -> origin.offset(0, a, b);
                    case Y -> origin.offset(a, 0, b);
                    case Z -> origin.offset(a, b, 0);
                };
                targets.add(pos);
            }
        }

        int cost = NanobotConfig.get().EXCAVATOR_ENERGY_PER_BLOCK;
        areaBreaking = true;
        try {
            for (BlockPos pos : targets) {
                if (NaniteGear.energy(stack) < cost * 2) break; // keep energy for the origin block
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                float hardness = state.getDestroySpeed(level, pos);
                if (hardness < 0 || hardness > Math.max(originHardness, 0) + 5f) continue;
                if (!stack.isCorrectToolForDrops(state)) continue;
                player.gameMode.destroyBlock(pos);
                if (!(player.getMainHandItem().getItem() instanceof NaniteExcavatorItem)) break;
            }
        } finally {
            areaBreaking = false;
        }
    }

    // ------------------------------------------------------------ structure builder support

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModItems.STRUCTURE_BUILDER.get())) return;
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof NanobotBeaconBE beacon)) return;

        event.setCanceled(true);
        event.setCancellationResult(event.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
        if (event.getLevel().isClientSide()) return;
        if (!FeatureConfig.isEnabled("structure_builder") || beacon.getStructure() == null) return;

        NanobotStructureBuilder.build(event.getLevel(), event.getPos(), event.getEntity(), beacon.getStructure().toString());
    }
}
