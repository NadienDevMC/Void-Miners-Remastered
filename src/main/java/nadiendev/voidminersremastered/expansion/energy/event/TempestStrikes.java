package nadiendev.voidminersremastered.expansion.energy.event;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.entity.TempestCollectorBE;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Pulls natural lightning bolts onto the nearest loaded Tempest Collector in range. */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class TempestStrikes {
    public static final String CAPTURED_TAG = "voidminers_tempest_captured";

    private static final Map<ResourceKey<Level>, Set<BlockPos>> COLLECTORS = new HashMap<>();

    private TempestStrikes() {}

    public static void register(Level level, BlockPos pos) {
        COLLECTORS.computeIfAbsent(level.dimension(), key -> new HashSet<>()).add(pos.immutable());
    }

    public static void unregister(Level level, BlockPos pos) {
        Set<BlockPos> set = COLLECTORS.get(level.dimension());
        if (set != null) set.remove(pos);
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt)) return;
        Level level = event.getLevel();
        if (level.isClientSide() || event.loadedFromDisk()) return;
        if (bolt.entityTags().contains(CAPTURED_TAG)) return;
        if (!EnergyConfig.get().tempestAttractNaturalLightning) return;

        Set<BlockPos> positions = COLLECTORS.get(level.dimension());
        if (positions == null || positions.isEmpty()) return;

        TempestCollectorBE best = null;
        double bestDistance = Double.MAX_VALUE;
        List<BlockPos> stale = new ArrayList<>();

        for (BlockPos pos : positions) {
            if (!level.isLoaded(pos)) continue;
            BlockEntity entity = level.getBlockEntity(pos);
            if (!(entity instanceof TempestCollectorBE collector)) {
                stale.add(pos);
                continue;
            }
            if (!collector.canCapture() || collector.getBuffer().isFull()) continue;

            BlockPos tip = collector.tipPos();
            double dx = tip.getX() + 0.5 - bolt.getX();
            double dz = tip.getZ() + 0.5 - bolt.getZ();
            double distance = dx * dx + dz * dz;
            int radius = collector.config().captureRadius;
            if (distance <= (double) radius * radius && distance < bestDistance) {
                best = collector;
                bestDistance = distance;
            }
        }
        stale.forEach(positions::remove);

        if (best == null) return;

        bolt.snapTo(Vec3.atBottomCenterOf(best.tipPos().above()));
        if (EnergyConfig.get().tempestCapturedBoltsVisualOnly) bolt.setVisualOnly(true);
        bolt.addTag(CAPTURED_TAG);
        best.onStrike();
    }
}
