package nadiendev.voidminersremastered.expansion.energy.multiblock;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.block.entity.EnergyMultiblockBE;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Server side registry that tells which energy multiblock controller owns each part block (frames, glass, cells...),
 * so every exterior face of a formed structure can expose an energy capability. In memory only: controllers refill it
 * when they validate their structure, and providers always re-validate against the controller before answering.
 * A part belongs to at most one controller (first valid owner wins).
 */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class StructurePorts {
    private static final Map<ResourceKey<Level>, Map<BlockPos, BlockPos>> OWNER = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Set<BlockPos>>> OWNED = new HashMap<>();

    private StructurePorts() {}

    @Nullable
    public static BlockPos ownerOf(Level level, BlockPos part) {
        Map<BlockPos, BlockPos> map = OWNER.get(level.dimension());
        return map == null ? null : map.get(part);
    }

    /** Claims the given part positions for a controller (releasing the ones it no longer has). */
    public static void claim(Level level, BlockPos controller, Collection<BlockPos> parts) {
        if (level.isClientSide()) return;
        Map<BlockPos, BlockPos> owner = OWNER.computeIfAbsent(level.dimension(), key -> new HashMap<>());
        Map<BlockPos, Set<BlockPos>> owned = OWNED.computeIfAbsent(level.dimension(), key -> new HashMap<>());
        BlockPos key = controller.immutable();

        Set<BlockPos> previous = owned.getOrDefault(key, Set.of());
        Set<BlockPos> now = new HashSet<>();
        for (BlockPos part : parts) {
            BlockPos current = owner.get(part);
            boolean free = current == null || current.equals(key) || !stillOwns(level, current, part);
            if (free) {
                now.add(part);
                if (!key.equals(current)) {
                    owner.put(part, key);
                    level.invalidateCapabilities(part);
                }
            }
        }
        for (BlockPos old : previous) {
            if (!now.contains(old)) {
                if (key.equals(owner.get(old))) owner.remove(old);
                level.invalidateCapabilities(old);
            }
        }
        if (now.isEmpty()) owned.remove(key);
        else owned.put(key, now);
    }

    /** Releases every part of a controller (structure broken, controller removed...). */
    public static void release(Level level, BlockPos controller) {
        if (level.isClientSide()) return;
        Map<BlockPos, Set<BlockPos>> owned = OWNED.get(level.dimension());
        Map<BlockPos, BlockPos> owner = OWNER.get(level.dimension());
        if (owned == null || owner == null) return;
        Set<BlockPos> parts = owned.remove(controller);
        if (parts == null) return;
        for (BlockPos part : parts) {
            if (controller.equals(owner.get(part))) owner.remove(part);
            level.invalidateCapabilities(part);
        }
    }

    /** Makes neighbours re-query the capability of every part of the controller (face configuration changed). */
    public static void invalidate(Level level, BlockPos controller) {
        if (level.isClientSide()) return;
        Map<BlockPos, Set<BlockPos>> owned = OWNED.get(level.dimension());
        if (owned == null) return;
        Set<BlockPos> parts = owned.get(controller);
        if (parts == null) return;
        for (BlockPos part : parts) level.invalidateCapabilities(part);
    }

    private static boolean stillOwns(Level level, BlockPos controller, BlockPos part) {
        if (!level.isLoaded(controller)) return false;
        BlockEntity entity = level.getBlockEntity(controller);
        return entity instanceof EnergyMultiblockBE machine
                && machine.ownsPort(part);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OWNER.clear();
        OWNED.clear();
    }
}
