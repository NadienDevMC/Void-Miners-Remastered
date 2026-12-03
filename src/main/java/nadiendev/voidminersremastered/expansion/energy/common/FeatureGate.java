package nadiendev.voidminersremastered.expansion.energy.common;

import nadiendev.voidminersremastered.config.FeatureConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class FeatureGate {
    private FeatureGate() {}

    /** True (and tells the player) when the feature is disabled. Only sends the message on the server. */
    public static boolean blocked(String featureKey, Level level, Player player) {
        if (FeatureConfig.isEnabled(featureKey)) return false;
        if (!level.isClientSide()) {
            EnergyUtil.message(player, Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED), true);
        }
        return true;
    }
}
