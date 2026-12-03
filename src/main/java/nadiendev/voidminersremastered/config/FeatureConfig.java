package nadiendev.voidminersremastered.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * On/off switches for every part of the mod (old and new).
 * <p>
 * File: {@code config/voidminers-features.json5}. Keys are hierarchical with dots:
 * {@code "void_miner": false} turns off every tier, {@code "void_miner.rubetine": false} only that tier.
 * <p>
 * A disabled feature stays registered (worlds never lose blocks), but:
 * it is hidden from the creative tab and JEI, its recipes are removed
 * (via the FeatureEnabledCondition recipe condition),
 * and its block entities / items must stop working (check {@link #isEnabled(String)} in tick / use).
 */
public final class FeatureConfig {
    public static final String CONFIG_FILE = "voidminers-features.json5";

    private static final Map<String, Boolean> DEFAULTS = new LinkedHashMap<>();
    private static final Map<String, Boolean> VALUES = new HashMap<>();
    private static final List<Binding> BINDINGS = new ArrayList<>();
    private static Map<Item, String> itemKeys = null;

    private record Binding(Supplier<? extends ItemLike> item, String key) {}

    private FeatureConfig() {}

    /** Declares a feature with its default value. Call before {@link #load()} (from ExpansionModule#declareFeatures). */
    public static void declare(String key, boolean enabledByDefault) {
        DEFAULTS.putIfAbsent(key, enabledByDefault);
    }

    public static void declare(String key) {
        declare(key, true);
    }

    /** Links an item/block to a feature, so it is hidden from the creative tab and JEI when disabled. */
    public static void bind(Supplier<? extends ItemLike> item, String key) {
        BINDINGS.add(new Binding(item, key));
        itemKeys = null;
    }

    /** True if the key and all of its parents ("a.b.c" -> "a", "a.b", "a.b.c") are enabled. Unknown keys are enabled. */
    public static boolean isEnabled(String key) {
        if (key == null || key.isEmpty()) return true;
        int idx = -1;
        do {
            idx = key.indexOf('.', idx + 1);
            String part = idx == -1 ? key : key.substring(0, idx);
            Boolean value = VALUES.getOrDefault(part, DEFAULTS.get(part));
            if (value != null && !value) return false;
        } while (idx != -1);
        return true;
    }

    public static boolean isItemEnabled(Item item) {
        if (itemKeys == null) {
            Map<Item, String> map = new HashMap<>();
            for (Binding binding : BINDINGS) {
                try {
                    map.put(binding.item().get().asItem(), binding.key());
                } catch (Exception ignored) {
                    // not registered yet
                    return true;
                }
            }
            itemKeys = map;
        }
        String key = itemKeys.get(item);
        return key == null || isEnabled(key);
    }

    /** Declares the switches of the content that existed before the expansion. */
    public static void declareBaseFeatures(List<String> tiers) {
        declare("void_miner");
        declare("solar_panel");
        for (String tier : tiers) {
            declare("void_miner." + tier);
            declare("solar_panel." + tier);
        }
        declare("structure_builder");
        declare("structure_deconstructor");
        declare("face_configurator");
        declare("storage_upgrades");
        declare("storage_upgrades.mk1");
        declare("storage_upgrades.mk2");
        declare("storage_upgrades.mk3");
    }

    public static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().setLenient().create();
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);

        JsonObject file = new JsonObject();
        if (Files.exists(path)) {
            try {
                JsonElement parsed = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) file = parsed.getAsJsonObject();
            } catch (IOException | JsonParseException e) {
                VoidMinersRemastered.LOGGER.error("Invalid {}: regenerating with defaults. {}", CONFIG_FILE, e.getMessage());
            }
        }

        VALUES.clear();
        JsonObject merged = new JsonObject();
        for (Map.Entry<String, Boolean> entry : DEFAULTS.entrySet()) {
            boolean value = entry.getValue();
            JsonElement existing = file.get(entry.getKey());
            if (existing != null && existing.isJsonPrimitive() && existing.getAsJsonPrimitive().isBoolean()) {
                value = existing.getAsBoolean();
            }
            VALUES.put(entry.getKey(), value);
            merged.addProperty(entry.getKey(), value);
        }
        // keep keys the user wrote that are not declared (e.g. from a newer version)
        for (Map.Entry<String, JsonElement> entry : file.entrySet()) {
            if (!merged.has(entry.getKey())) merged.add(entry.getKey(), entry.getValue());
        }

        try {
            Files.writeString(path, gson.toJson(merged), StandardCharsets.UTF_8);
        } catch (IOException e) {
            VoidMinersRemastered.LOGGER.error("Could not write {}", CONFIG_FILE, e);
        }
    }
}
