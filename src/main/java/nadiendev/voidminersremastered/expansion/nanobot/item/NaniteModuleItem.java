package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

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

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack module = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(module);

        ItemStack target = player.getOffhandItem();
        if (!(target.getItem() instanceof NaniteGear gear)) return InteractionResultHolder.pass(module);
        if (level.isClientSide) return InteractionResultHolder.success(module);

        if (!FeatureConfig.isEnabled("nanobot_gear.modules")) {
            player.displayClientMessage(Component.translatable("tooltip.voidminers.feature_disabled").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(module);
        }

        NanobotConfig cfg = NanobotConfig.get();
        if (kind == Kind.AREA) {
            if (!gear.acceptsAreaModules()) {
                player.displayClientMessage(Component.translatable("client_message.voidminersremastered.nanite_module.incompatible").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(module);
            }
            int installed = NaniteGear.areaModules(target);
            if (installed >= cfg.MAX_AREA_MODULES) {
                player.displayClientMessage(Component.translatable("client_message.voidminersremastered.nanite_module.full").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(module);
            }
            target.set(NanobotContent.AREA_MODULES.get(), installed + 1);
        } else {
            int installed = NaniteGear.capacityModules(target);
            if (installed >= cfg.MAX_CAPACITY_MODULES) {
                player.displayClientMessage(Component.translatable("client_message.voidminersremastered.nanite_module.full").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(module);
            }
            target.set(NanobotContent.CAPACITY_MODULES.get(), installed + 1);
        }

        if (!player.getAbilities().instabuild) module.shrink(1);
        level.playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.4f);
        player.displayClientMessage(Component.translatable("client_message.voidminersremastered.nanite_module.installed",
                target.getHoverName()).withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.consume(module);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NanobotConfig cfg = NanobotConfig.get();
        if (kind == Kind.AREA) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_module.area", cfg.MAX_AREA_MODULES).withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_module.capacity",
                    String.format("%,d", cfg.CAPACITY_MODULE_BONUS), cfg.MAX_CAPACITY_MODULES).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_module.howto").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
