package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Upgrade module for nanite gear. Install it by holding the module in the main hand and the gear in the off hand,
 * then using (right-clicking) the module.
 */
public class NaniteModuleItem extends Item {
    public enum Kind { CAPACITY, AREA }

    public final Kind kind;

    public NaniteModuleItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    /** Action bar message (Player#displayClientMessage is gone in 26.1.2; this item only messages on the server). */
    private static void message(Player player, Component component) {
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.sendSystemMessage(component, true);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack module = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        ItemStack target = player.getOffhandItem();
        if (!(target.getItem() instanceof NaniteGear gear)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (!FeatureConfig.isEnabled("nanobot_gear.modules")) {
            message(player, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        NanobotConfig cfg = NanobotConfig.get();
        if (kind == Kind.AREA) {
            if (!gear.acceptsAreaModules()) {
                message(player, Component.translatable("client_message.voidminersremastered.nanite_module.incompatible").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            int installed = NaniteGear.areaModules(target);
            if (installed >= cfg.MAX_AREA_MODULES) {
                message(player, Component.translatable("client_message.voidminersremastered.nanite_module.full").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            target.set(NanobotContent.AREA_MODULES.get(), installed + 1);
        } else {
            int installed = NaniteGear.capacityModules(target);
            if (installed >= cfg.MAX_CAPACITY_MODULES) {
                message(player, Component.translatable("client_message.voidminersremastered.nanite_module.full").withStyle(ChatFormatting.RED));
                return InteractionResult.FAIL;
            }
            target.set(NanobotContent.CAPACITY_MODULES.get(), installed + 1);
        }

        if (!player.getAbilities().instabuild) module.shrink(1);
        level.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
        message(player, Component.translatable("client_message.voidminersremastered.nanite_module.installed",
                target.getHoverName()).withStyle(ChatFormatting.GREEN));
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        NanobotConfig cfg = NanobotConfig.get();
        if (kind == Kind.AREA) {
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_module.area", cfg.MAX_AREA_MODULES).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_module.capacity",
                    String.format("%,d", cfg.CAPACITY_MODULE_BONUS), cfg.MAX_CAPACITY_MODULES).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_module.howto").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
