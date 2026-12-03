package nadiendev.voidminersremastered.expansion.mining.client;

import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Client-only entry points called from common code (only ever invoked when level.isClientSide). */
public final class MiningClientHooks {
    private MiningClientHooks() {}

    public static void openYieldOracle(MinerKind kind, int tier, ResourceKey<Level> dimension) {
        Minecraft.getInstance().gui.setScreen(new YieldOracleScreen(kind, tier, dimension));
    }
}
