package nadiendev.voidminersremastered.expansion.nanobot;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.item.NaniteGear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Applies the beacon effects to players (called from the player tick every EFFECT_REFRESH_INTERVAL ticks)
 * and cleans flight up when it is no longer granted.
 */
public final class NanobotEffectHandler {
    private static final float DEFAULT_FLYING_SPEED = 0.05f;

    /** Players whose mayfly was granted by a nanite beacon. */
    private static final Set<UUID> FLIGHT_GRANTED = new HashSet<>();
    /** Players whose flying speed was changed by a nanite beacon. */
    private static final Set<UUID> SPEED_CHANGED = new HashSet<>();

    private NanobotEffectHandler() {}

    public static void refresh(ServerPlayer player) {
        long now = player.level().getServer().getTickCount();
        List<NanobotBeaconRegistry.ActiveBeacon> beacons = NanobotBeaconRegistry.affecting(player, now);

        Map<NanobotEffect, Integer> levels = new EnumMap<>(NanobotEffect.class);
        for (NanobotBeaconRegistry.ActiveBeacon beacon : beacons) {
            beacon.levels().forEach((effect, level) -> levels.merge(effect, level, Integer::max));
        }
        // effects disabled after the beacon published them
        levels.keySet().removeIf(effect -> !FeatureConfig.isEnabled(effect.featureKey()));

        NanobotConfig cfg = NanobotConfig.get();
        for (Map.Entry<NanobotEffect, Integer> entry : levels.entrySet()) {
            NanobotEffect effect = entry.getKey();
            int level = entry.getValue();
            if (effect.mobEffect != null) {
                applyPotion(player, effect, level - 1);
            } else if (effect == NanobotEffect.SATURATION) {
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20f);
            }
        }

        updateFlight(player, levels.getOrDefault(NanobotEffect.FLIGHT, 0) > 0);
        updateFlightSpeed(player, levels.getOrDefault(NanobotEffect.FLIGHT_SPEED, 0), cfg);

        wirelessCharge(player, beacons, cfg);
    }

    private static void applyPotion(ServerPlayer player, NanobotEffect effect, int amplifier) {
        int duration = effect == NanobotEffect.NIGHT_VISION ? 400 : 200;
        MobEffectInstance current = player.getEffect(effect.mobEffect);
        if (current != null) {
            if (current.getAmplifier() > amplifier) return;
            if (current.getAmplifier() == amplifier && (current.isInfiniteDuration() || current.getDuration() > duration - 60)) return;
        }
        player.addEffect(new MobEffectInstance(effect.mobEffect, duration, amplifier, true, false, true));
    }

    private static void updateFlight(ServerPlayer player, boolean granted) {
        UUID id = player.getUUID();
        Abilities abilities = player.getAbilities();
        boolean survivalLike = !player.isCreative() && !player.isSpectator();

        if (granted) {
            FLIGHT_GRANTED.add(id);
            if (survivalLike && !abilities.mayfly) {
                abilities.mayfly = true;
                player.onUpdateAbilities();
            }
        } else if (FLIGHT_GRANTED.remove(id)) {
            revokeFlight(player);
        }
    }

    private static void updateFlightSpeed(ServerPlayer player, int level, NanobotConfig cfg) {
        UUID id = player.getUUID();
        Abilities abilities = player.getAbilities();
        if (level > 0) {
            float speed = DEFAULT_FLYING_SPEED * (1f + level * cfg.FLIGHT_SPEED_BONUS_PER_LEVEL);
            SPEED_CHANGED.add(id);
            if (Math.abs(abilities.getFlyingSpeed() - speed) > 1.0e-4f) {
                abilities.setFlyingSpeed(speed);
                player.onUpdateAbilities();
            }
        } else if (SPEED_CHANGED.remove(id)) {
            abilities.setFlyingSpeed(DEFAULT_FLYING_SPEED);
            player.onUpdateAbilities();
        }
    }

    /** Removes the flight given by a beacon without touching creative/spectator flight. */
    private static void revokeFlight(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator()) return;
        Abilities abilities = player.getAbilities();
        boolean wasFlying = abilities.flying;
        abilities.mayfly = false;
        abilities.flying = false;
        player.onUpdateAbilities();
        if (wasFlying) {
            // a soft landing instead of a deadly fall when the beacon stops
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false, true));
        }
    }

    /** Called on logout / server stop / death so a saved player never keeps beacon flight. */
    public static void cleanup(ServerPlayer player) {
        UUID id = player.getUUID();
        if (FLIGHT_GRANTED.remove(id)) {
            revokeFlight(player);
        }
        if (SPEED_CHANGED.remove(id)) {
            player.getAbilities().setFlyingSpeed(DEFAULT_FLYING_SPEED);
            player.onUpdateAbilities();
        }
    }

    public static void clearAll() {
        FLIGHT_GRANTED.clear();
        SPEED_CHANGED.clear();
    }

    private static void wirelessCharge(ServerPlayer player, List<NanobotBeaconRegistry.ActiveBeacon> beacons, NanobotConfig cfg) {
        if (!FeatureConfig.isEnabled("nanobot_gear.wireless_charging") || cfg.WIRELESS_CHARGE_PER_ITEM <= 0) return;

        for (NanobotBeaconRegistry.ActiveBeacon beacon : beacons) {
            if (!beacon.personal()) continue;
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!(stack.getItem() instanceof NaniteGear gear) || !FeatureConfig.isEnabled(gear.featureKey())) continue;
                int missing = NaniteGear.capacity(stack) - NaniteGear.energy(stack);
                if (missing <= 0) continue;
                int drained = beacon.beacon().drainForCharging(Math.min(missing, cfg.WIRELESS_CHARGE_PER_ITEM));
                if (drained <= 0) return;
                NaniteGear.charge(stack, drained);
            }
        }
    }
}
