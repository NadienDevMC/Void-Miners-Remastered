package nadiendev.voidminersremastered.expansion.energy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import nadiendev.voidminersremastered.VoidMinersRemastered;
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
 * Every number of the energy module. File: {@code config/voidminers-energy.json5}.
 * Missing keys are filled with the defaults (same merge approach as SolarConfigLoader), user values are kept.
 */
public final class EnergyConfig {
    public static final String CONFIG_FILE = "voidminers-energy.json5";

    private static EnergyConfig INSTANCE = new EnergyConfig();

    public static EnergyConfig get() {
        return INSTANCE;
    }

    // ---------------------------------------------------------------- general
    /** Ticks between two structure checks of a multiblock controller. */
    public int structureCheckInterval = 20;

    // ---------------------------------------------------------------- tempest collector
    public boolean tempestAttractNaturalLightning = true;
    /** Captured bolts do not set fire nor hurt entities. */
    public boolean tempestCapturedBoltsVisualOnly = true;
    public Map<String, TempestTier> tempestCollector = tiers(
            i -> new TempestTier(
                    5_000_000L * (1L << i),        // capacity
                    250_000L * (1L << i),          // FE per captured strike
                    0.0015 + 0.0005 * i,           // chance per tick to call down its own strike while thundering
                    48 + 8 * i,                    // capture radius (blocks)
                    10L * (1L << i),               // rainfall condenser FE/t while raining
                    2L * (1L << i)                 // ion siphon FE/t, any weather
            )
    );

    /** Blocks of Storm Conduit mast between the top ring of the base and the Storm Spire (restart needed to change). */
    public Map<String, Integer> tempestMastHeight = tiers(i -> 8 + 2 * i);

    // ---------------------------------------------------------------- void battery (multiblock storage)
    public Map<String, ReservoirTier> voidReservoir = tiers(
            i -> new ReservoirTier(50_000_000L * pow(8, i), 10_000L * pow(4, i))
    );

    // ---------------------------------------------------------------- wireless charging (inside the Void Battery)
    /** Range in chunks (same dimension) for opted-in players without cards. */
    public int wirelessBaseRangeChunks = 50;
    /** Cards keep the battery chunk loaded. */
    public boolean cardsChunkLoad = true;
    /** Radius (in chunks) of the area kept loaded by cards, 0 = own chunk only. */
    public int cardsChunkLoadRadius = 0;
    public boolean chargeMain = true;
    public boolean chargeHotbar = true;
    public boolean chargeOffhand = true;
    public boolean chargeArmor = true;
    public boolean chargeCurios = true;
    /** Max FE inserted into one item per tick. */
    public long wirelessMaxPerItemPerTick = 100_000L;
    /** Max FE sent to one player per tick (all items). */
    public long wirelessMaxPerPlayerPerTick = 1_000_000L;
    /** LOWEST_PERCENT_FIRST or SLOT_ORDER. */
    public String wirelessPriority = "LOWEST_PERCENT_FIRST";

    // ---------------------------------------------------------------- heat / cooling
    /** Heat (0..100) gained per working tick, by crystal tier. */
    public Map<String, Double> heatGainPerTick = tiers(i -> switch (i) {
        case 0, 1, 2, 3 -> 0.0;
        case 4 -> 0.005;
        case 5 -> 0.01;
        case 6 -> 0.02;
        case 7 -> 0.035;
        default -> 0.05;
    });
    /** Heat gain multiplier per machine id. Unknown machines use 1. */
    public Map<String, Double> machineHeatMultiplier = new LinkedHashMap<>(Map.of(
            "void_miner", 1.0,
            "solar_panel", 0.6,
            "tempest_collector", 0.5
    ));
    /** Heat lost every tick, always. */
    public double passiveCoolingPerTick = 0.002;
    /** Extra heat lost per tick while the machine is idle. */
    public double idleCoolingPerTick = 0.02;
    /** Heat lost per tick for each point of cooling power. */
    public double coolingPerPowerPerTick = 0.004;
    /** Heat at which the output penalty starts. */
    public double penaltyStartHeat = 50.0;
    /** Output multiplier at 100 heat. */
    public double minEfficiency = 0.25;
    /** Cooling power of each coolant vent. */
    public Map<String, Integer> coolingPower = new LinkedHashMap<>(Map.of(
            "hydro", 1,
            "frost", 3,
            "cryo", 6,
            "stasis", 12
    ));

    // ================================================================= types
    public static final class TempestTier {
        public long capacity;
        public long energyPerStrike;
        public double strikeChancePerTick;
        public int captureRadius;
        public long rainfallCondenserFePerTick;
        public long ionSiphonFePerTick;

        public TempestTier(long capacity, long energyPerStrike, double strikeChancePerTick, int captureRadius,
                           long rainfallCondenserFePerTick, long ionSiphonFePerTick) {
            this.capacity = capacity;
            this.energyPerStrike = energyPerStrike;
            this.strikeChancePerTick = strikeChancePerTick;
            this.captureRadius = captureRadius;
            this.rainfallCondenserFePerTick = rainfallCondenserFePerTick;
            this.ionSiphonFePerTick = ionSiphonFePerTick;
        }
    }

    // ================================================================= getters with safe fallbacks
    public static final class ReservoirTier {
        public long capacity;
        public long maxTransferPerTick;

        public ReservoirTier(long capacity, long maxTransferPerTick) {
            this.capacity = capacity;
            this.maxTransferPerTick = maxTransferPerTick;
        }
    }

    public int mastHeight(String tier) {
        Integer value = tempestMastHeight.get(tier);
        return value == null ? 8 : Math.max(1, Math.min(value, 200));
    }

    public ReservoirTier reservoir(String tier) {
        ReservoirTier value = voidReservoir.get(tier);
        return value != null ? value : new ReservoirTier(0, 0);
    }

    public TempestTier tempest(String tier) {
        TempestTier value = tempestCollector.get(tier);
        return value != null ? value : new TempestTier(0, 0, 0, 0, 0, 0);
    }

    // ================================================================= helpers
    private interface TierFactory<T> {
        T create(int index);
    }

    private static <T> Map<String, T> tiers(TierFactory<T> factory) {
        Map<String, T> map = new LinkedHashMap<>();
        for (int i = 0; i < VoidMinersRemastered.TIERS.size(); i++) {
            map.put(VoidMinersRemastered.TIERS.get(i), factory.create(i));
        }
        return map;
    }

    private static long pow(long base, int exp) {
        long result = 1;
        for (int i = 0; i < exp; i++) result *= base;
        return result;
    }

    // ================================================================= load / merge
    public static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().setLenient().create();
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);

        JsonObject defaults = gson.toJsonTree(new EnergyConfig()).getAsJsonObject();
        JsonObject file = null;

        if (Files.exists(path)) {
            try {
                JsonElement parsed = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) file = parsed.getAsJsonObject();
            } catch (IOException | JsonParseException e) {
                VoidMinersRemastered.LOGGER.error("Invalid {}: regenerating with defaults. {}", CONFIG_FILE, e.getMessage());
            }
        }

        if (file == null) file = new JsonObject();
        merge(file, defaults);

        try {
            EnergyConfig loaded = gson.fromJson(file, EnergyConfig.class);
            INSTANCE = loaded != null ? loaded : new EnergyConfig();
        } catch (JsonParseException e) {
            VoidMinersRemastered.LOGGER.error("Invalid values in {}: using defaults. {}", CONFIG_FILE, e.getMessage());
            INSTANCE = new EnergyConfig();
            file = defaults;
        }

        try {
            Files.writeString(path, gson.toJson(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            VoidMinersRemastered.LOGGER.error("Could not write {}", CONFIG_FILE, e);
        }
    }

    /** Adds to target every key of source that it does not have (recursive for objects). */
    private static void merge(JsonObject target, JsonObject source) {
        for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
            JsonElement existing = target.get(entry.getKey());
            if (entry.getValue().isJsonObject()) {
                if (existing == null || !existing.isJsonObject()) {
                    target.add(entry.getKey(), entry.getValue().deepCopy());
                } else {
                    merge(existing.getAsJsonObject(), entry.getValue().getAsJsonObject());
                }
            } else if (existing == null) {
                target.add(entry.getKey(), entry.getValue().deepCopy());
            }
        }
    }
}
