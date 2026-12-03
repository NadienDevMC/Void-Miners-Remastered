package nadiendev.voidminersremastered.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Settings of the utility items (voidminers-tools.json5). */
public final class ToolsConfigLoader {
    public static final String CONFIG_FILE = "voidminers-tools.json5";
    private static final int DEFAULT_MAX_BLOCKS = 2048;
    private static final ToolsConfigLoader INSTANCE = new ToolsConfigLoader();

    /** Most structure blocks the Structure Deconstructor removes in one use. */
    private int maxBlocksPerUse = DEFAULT_MAX_BLOCKS;

    private ToolsConfigLoader() {}

    public static ToolsConfigLoader getInstance() {
        return INSTANCE;
    }

    public int maxBlocksPerUse() {
        return Math.max(1, maxBlocksPerUse);
    }

    public void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().setLenient().create();
        Path path = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);

        JsonObject file = new JsonObject();
        if (Files.exists(path)) {
            try {
                JsonElement parsed = gson.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) file = parsed.getAsJsonObject();
            } catch (IOException | RuntimeException e) {
                VoidMinersRemastered.LOGGER.error("Invalid {}, using defaults: {}", CONFIG_FILE, e.getMessage());
            }
        }

        maxBlocksPerUse = DEFAULT_MAX_BLOCKS;
        if (file.has("maxBlocksPerUse") && file.get("maxBlocksPerUse").isJsonPrimitive()) {
            try {
                maxBlocksPerUse = file.get("maxBlocksPerUse").getAsInt();
            } catch (NumberFormatException ignored) {
                maxBlocksPerUse = DEFAULT_MAX_BLOCKS;
            }
        }
        file.addProperty("maxBlocksPerUse", maxBlocksPerUse);

        try {
            Files.writeString(path, gson.toJson(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            VoidMinersRemastered.LOGGER.error("Could not write {}: {}", CONFIG_FILE, e.getMessage());
        }
    }
}
