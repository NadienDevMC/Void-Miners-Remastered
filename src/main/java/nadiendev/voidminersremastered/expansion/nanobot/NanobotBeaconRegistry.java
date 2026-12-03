package nadiendev.voidminersremastered.expansion.nanobot;

import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side list of the beacons that are working right now. Working beacons republish themselves every tick;
 * an entry that is not refreshed (chunk unloaded, beacon broken, no power...) expires on its own.
 */
public final class NanobotBeaconRegistry {
    /** Ticks an entry survives without being refreshed. */
    public static final int EXPIRY_TICKS = 40;

    private static final Map<GlobalPos, ActiveBeacon> ACTIVE = new HashMap<>();

    private NanobotBeaconRegistry() {}

    public record ActiveBeacon(NanobotBeaconBE beacon, ResourceKey<Level> dimension, BlockPos pos, BlockPos center, boolean personal,
                               @Nullable UUID owner, int radius, Map<NanobotEffect, Integer> levels, long expiresAt) {

        public boolean affects(ServerPlayer player, long now) {
            if (now > expiresAt || beacon.isRemoved()) return false;
            if (personal) {
                return owner != null && owner.equals(player.getUUID());
            }
            if (!player.level().dimension().equals(dimension)) return false;
            BlockPos p = player.blockPosition();
            return Math.abs(p.getX() - center.getX()) <= radius
                    && Math.abs(p.getY() - center.getY()) <= radius
                    && Math.abs(p.getZ() - center.getZ()) <= radius;
        }
    }

    public static void publish(ActiveBeacon beacon) {
        ACTIVE.put(GlobalPos.of(beacon.dimension(), beacon.pos()), beacon);
    }

    public static void remove(ResourceKey<Level> dimension, BlockPos pos) {
        ACTIVE.remove(GlobalPos.of(dimension, pos));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    /** Beacons that currently affect the player (expired entries are dropped). */
    public static List<ActiveBeacon> affecting(ServerPlayer player, long now) {
        List<ActiveBeacon> result = new ArrayList<>();
        ACTIVE.values().removeIf(entry -> now > entry.expiresAt() || entry.beacon().isRemoved());
        for (ActiveBeacon entry : ACTIVE.values()) {
            if (entry.affects(player, now)) result.add(entry);
        }
        return result;
    }

    public static Collection<ActiveBeacon> all() {
        return ACTIVE.values();
    }
}
