package nadiendev.voidminersremastered.config;

import nadiendev.voidminersremastered.expansion.ExpansionModules;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.NotNull;

public class ConfigReloadListener implements ResourceManagerReloadListener {

    @SuppressWarnings("null")
    @Override
    public void onResourceManagerReload(@NotNull ResourceManager pResourceManager) {
        FeatureConfig.load();
        MinerConfigLoader.getInstance().load();
        SolarConfigLoader.getInstance().load();
        ToolsConfigLoader.getInstance().load();
        ExpansionModules.forEach(module -> module.loadConfig());
    }
}
