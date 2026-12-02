package nadiendev.voidminersremastered.expansion.nanobot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.Expose;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every number of the nanobot module. File: {@code config/voidminers-nanobots.json5}.
 * Same pattern as SolarConfigLoader: Gson {@link Expose} fields, missing keys are merged from the defaults.
 */
public class NanobotConfig {
    public static final String CONFIG_FILE = "voidminers-nanobots.json5";
    private static NanobotConfig INSTANCE = new NanobotConfig();

    public static NanobotConfig get() {
        return INSTANCE;
    }

    // ---------------------------------------------------------------- beacons

    /** Nanite Spire (area beacon): radius of the cube around the controller, energy buffer and max effect level per tier. */
    @Expose
    public Map<String, BeaconTierConfig> SPIRE_TIERS = defaultTiers(true);

    /** Nanite Tether (personal beacon): radius is ignored (no distance limit). */
    @Expose
    public Map<String, BeaconTierConfig> TETHER_TIERS = defaultTiers(false);

    @Expose
    public int SPIRE_BASE_CONSUMPTION = 1024;

    @Expose
    public int TETHER_BASE_CONSUMPTION = 512;

    /** FE/t added by every active (non-null) effect modifier. */
    @Expose
    public int CONSUMPTION_PER_MODIFIER = 64;

    /** Absolute max level of every effect (the tier cap also applies; the lower one wins). Resistance 5 = 100% damage reduction. */
    @Expose
    public Map<String, Integer> EFFECT_MAX_LEVEL = defaultEffectCaps();

    /** How often (ticks) players get their beacon effects refreshed. */
    @Expose
    public int EFFECT_REFRESH_INTERVAL = 10;

    /** Flight speed bonus per Flight Speed level (0.5 = +50% per level over the vanilla 0.05). */
    @Expose
    public float FLIGHT_SPEED_BONUS_PER_LEVEL = 0.5f;

    // ---------------------------------------------------------------- gear

    @Expose
    public int ARMOR_ENERGY_CAPACITY = 1_000_000;

    @Expose
    public int EXCAVATOR_ENERGY_CAPACITY = 1_000_000;

    /** Extra capacity given by every Capacitor Cell module. */
    @Expose
    public int CAPACITY_MODULE_BONUS = 1_000_000;

    @Expose
    public int MAX_CAPACITY_MODULES = 4;

    /** Max Excavation Lattice modules: each one adds 1 to the area radius (radius 1 = 3x3, 2 = 5x5...). */
    @Expose
    public int MAX_AREA_MODULES = 2;

    /** Area radius of the Nanite Excavator without modules (1 = 3x3). Sneak to mine a single block. */
    @Expose
    public int EXCAVATOR_BASE_AREA_RADIUS = 1;

    @Expose
    public float EXCAVATOR_MINING_SPEED = 12f;

    @Expose
    public float EXCAVATOR_ATTACK_DAMAGE = 7f;

    @Expose
    public int EXCAVATOR_ENERGY_PER_BLOCK = 200;

    /** Fraction of incoming damage absorbed by every charged armor piece (4 pieces x 0.22 = 88%). */
    @Expose
    public float ARMOR_ABSORB_PER_PIECE = 0.22f;

    /** FE spent per point of damage absorbed. */
    @Expose
    public int ARMOR_ENERGY_PER_DAMAGE = 250;

    /** Max FE/t that cables/chargers can push into a gear item. */
    @Expose
    public int GEAR_TRANSFER_RATE = 100_000;

    /** FE sent to every nanite gear item each refresh by its owner's working Nanite Tether. */
    @Expose
    public int WIRELESS_CHARGE_PER_ITEM = 20_000;

    // ---------------------------------------------------------------- records

    public record BeaconTierConfig(@Expose int radius, @Expose int energyCapacity, @Expose int maxEffectLevel) {}

    public BeaconTierConfig spire(String tier) {
        return SPIRE_TIERS.getOrDefault(tier, new BeaconTierConfig(32, 1_000_000, 1));
    }

    public BeaconTierConfig tether(String tier) {
        return TETHER_TIERS.getOrDefault(tier, new BeaconTierConfig(0, 1_000_000, 1));
    }

    public int effectCap(NanobotEffect effect) {
        return Math.max(0, EFFECT_MAX_LEVEL.getOrDefault(effect.id, effect.defaultMaxLevel));
    }

    private static Map<String, BeaconTierConfig> defaultTiers(boolean spire) {
        Map<String, BeaconTierConfig> map = new LinkedHashMap<>();
        List<String> tiers = VoidMinersRemastered.TIERS;
        int[] maxLevel = {1, 1, 2, 2, 3, 3, 4, 5, 5};
        for (int i = 0; i < tiers.size(); i++) {
            // 32 at the first tier, 112 at the last one, linear in between
            int radius = spire ? Math.round(32 + (112 - 32) * (i / (float) (tiers.size() - 1))) : 0;
            int capacity = (spire ? 1_000_000 : 500_000) << i;
            map.put(tiers.get(i), new BeaconTierConfig(radius, capacity, maxLevel[Math.min(i, maxLevel.length - 1)]));
        }
        return map;
    }

    private static Map<String, Integer> defaultEffectCaps() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (NanobotEffect effect : NanobotEffect.values()) {
            map.put(effect.id, effect.defaultMaxLevel);
        }
        return map;
    }

    // ---------------------------------------------------------------- loading

    public static void load() {
        Gson gson = new GsonBuilder()
                .excludeFieldsWithoutExposeAnnotation()
                .setPrettyPrinting()
                .setLenient()
                .create();
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);

        JsonObject defaults = gson.toJsonTree(new NanobotConfig()).getAsJsonObject();
        JsonObject merged = defaults;

        if (Files.exists(path)) {
            try {
                JsonElement parsed = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) {
                    merged = parsed.getAsJsonObject();
                    mergeJsonObjects(merged, defaults);
                }
            } catch (IOException | JsonParseException e) {
                VoidMinersRemastered.LOGGER.error("Invalid {}: regenerating with defaults. {}", CONFIG_FILE, e.getMessage());
                merged = defaults;
            }
        }

        try {
            NanobotConfig loaded = gson.fromJson(merged, NanobotConfig.class);
            INSTANCE = loaded != null ? loaded : new NanobotConfig();
        } catch (JsonParseException e) {
            VoidMinersRemastered.LOGGER.error("Could not read {}: using defaults. {}", CONFIG_FILE, e.getMessage());
            INSTANCE = new NanobotConfig();
            merged = defaults;
        }

        try {
            Files.writeString(path, gson.toJson(merged), StandardCharsets.UTF_8);
        } catch (IOException e) {
            VoidMinersRemastered.LOGGER.error("Could not write {}", CONFIG_FILE, e);
        }
    }

    private static void mergeJsonObjects(JsonObject target, JsonObject source) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if (value.isJsonObject()) {
                JsonObject nested = target.has(key) && target.get(key).isJsonObject() ? target.getAsJsonObject(key) : null;
                if (nested == null) {
                    nested = new JsonObject();
                    target.add(key, nested);
                }
                mergeJsonObjects(nested, value.getAsJsonObject());
            } else if (!target.has(key)) {
                target.add(key, value);
            }
        }
    }
}
