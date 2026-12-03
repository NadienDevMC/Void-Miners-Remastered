package nadiendev.voidminersremastered.event;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Items and block items of disabled features (voidminers-features.json5) can't be used or placed.
 */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public class FeatureGuardEvents {

    private static boolean isDisabled(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(VoidMinersRemastered.MODID)) return false;
        return !FeatureConfig.isItemEnabled(stack.getItem());
    }

    private static void warn(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isDisabled(event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            warn(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isDisabled(event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            warn(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (isDisabled(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
        }
    }
}
