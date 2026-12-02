package nadiendev.voidminersremastered.expansion.mining;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.Expose;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.MinerConfigLoader;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Numbers of the mining expansion. File: {@code config/voidminers-mining.json5}.
 * Missing keys are added with their defaults, existing values are kept (same merge as voidminers-miners.json5).
 * The server sends its copy to every client (the Yield Oracle and JEI use it).
 */
public final class MiningConfig {
    public static final String CONFIG_FILE = "voidminers-mining.json5";
    private static final List<String> TIERS = VoidMinersRemastered.TIERS;

    private static MiningConfig INSTANCE = new MiningConfig();

    public static MiningConfig get() {
        return INSTANCE;
    }

    // ---------------------------------------------------------------- records

    public record MinerTier(@Expose int energyStorage, @Expose int duration, @Expose int energyPerTick) {}

    /**
     * targetItem: item id. chargesPerItem: miner cycles one resonator item lasts.
     * guaranteed=true: every charged cycle outputs the target (if the miner can produce it there).
     * guaranteed=false: the target's weight is multiplied by weightMultiplier.
     */
    public record ResonatorSettings(@Expose String targetItem, @Expose int chargesPerItem, @Expose boolean guaranteed, @Expose float weightMultiplier) {}


    // ---------------------------------------------------------------- values

    /** Void Resourceful Laser: energy storage, duration (ticks per output) and FE/tick per tier. */
    @Expose
    public Map<String, MinerTier> RESOURCEFUL_LASER = minerTiers(
            new int[]{25_000_000, 50_000_000, 100_000_000, 250_000_000, 500_000_000, 750_000_000, 1_000_000_000, 1_500_000_000, Integer.MAX_VALUE},
            new int[]{200, 180, 160, 140, 120, 100, 80, 60, 40},
            new int[]{1_500, 2_200, 3_200, 4_500, 6_500, 9_000, 13_000, 19_000, 30_000});

    @Expose
    public Map<String, ResonatorSettings> RESONATORS = defaultResonators();

    // ---------------------------------------------------------------- accessors

    public MinerConfigLoader.ControllerConfig laserConfig(String tier) {
        MinerTier t = RESOURCEFUL_LASER == null ? null : RESOURCEFUL_LASER.get(tier);
        if (t == null) return new MinerConfigLoader.ControllerConfig(0, 0, 0, Map.of());
        return new MinerConfigLoader.ControllerConfig(t.energyStorage(), t.duration(), t.energyPerTick(), Map.of());
    }

    public ResonatorSettings resonator(String id) {
        return RESONATORS == null ? null : RESONATORS.get(id);
    }

    // ---------------------------------------------------------------- defaults

    private static Map<String, MinerTier> minerTiers(int[] storage, int[] duration, int[] perTick) {
        Map<String, MinerTier> map = new LinkedHashMap<>();
        for (int i = 0; i < TIERS.size(); i++) {
            map.put(TIERS.get(i), new MinerTier(storage[i], duration[i], perTick[i]));
        }
        return map;
    }


    private static Map<String, ResonatorSettings> defaultResonators() {
        Map<String, ResonatorSettings> map = new LinkedHashMap<>();
        map.put("diamond_resonator", new ResonatorSettings("minecraft:diamond_ore", 16, true, 1f));
        map.put("emerald_resonator", new ResonatorSettings("minecraft:emerald_ore", 16, true, 1f));
        map.put("debris_resonator", new ResonatorSettings("minecraft:ancient_debris", 8, true, 1f));
        map.put("umbraline_resonator", new ResonatorSettings("voidminersremastered:umbraline_shard", 32, false, 25f));
        map.put("star_resonator", new ResonatorSettings("minecraft:nether_star", 4, true, 1f));
        return map;
    }

    // ---------------------------------------------------------------- io

    private static Gson gson() {
        return new GsonBuilder().excludeFieldsWithoutExposeAnnotation().setPrettyPrinting().setLenient().create();
    }

    public static void load() {
        Gson gson = gson();
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        JsonObject defaults = gson.toJsonTree(new MiningConfig()).getAsJsonObject();
        JsonObject merged = defaults;

        if (Files.exists(path)) {
            try {
                JsonElement parsed = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) {
                    merged = parsed.getAsJsonObject();
                    merge(merged, defaults);
                }
            } catch (IOException | JsonParseException e) {
                VoidMinersRemastered.LOGGER.error("Invalid {}: regenerating with defaults. {}", CONFIG_FILE, e.getMessage());
                merged = defaults;
            }
        }

        try {
            INSTANCE = gson.fromJson(merged, MiningConfig.class);
        } catch (JsonParseException e) {
            VoidMinersRemastered.LOGGER.error("Invalid values in {}: using defaults. {}", CONFIG_FILE, e.getMessage());
            INSTANCE = new MiningConfig();
            merged = defaults;
        }

        try {
            Files.writeString(path, gson.toJson(merged), StandardCharsets.UTF_8);
        } catch (IOException e) {
            VoidMinersRemastered.LOGGER.error("Could not write {}", CONFIG_FILE, e);
        }
    }

    /** Only adds missing keys (nested objects are merged too). */
    private static void merge(JsonObject target, JsonObject source) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            JsonElement value = entry.getValue();
            if (!target.has(entry.getKey())) {
                target.add(entry.getKey(), value.deepCopy());
            } else if (value.isJsonObject() && target.get(entry.getKey()).isJsonObject()) {
                merge(target.getAsJsonObject(entry.getKey()), value.getAsJsonObject());
            }
        }
    }

    public static String toJson() {
        return gson().toJson(INSTANCE);
    }

    /** Client side: replaces the local copy with the server's. */
    public static void applyJson(String json) {
        try {
            MiningConfig parsed = gson().fromJson(json, MiningConfig.class);
            if (parsed != null) INSTANCE = parsed;
        } catch (JsonParseException e) {
            VoidMinersRemastered.LOGGER.error("Could not read the mining config sent by the server", e);
        }
    }
}
