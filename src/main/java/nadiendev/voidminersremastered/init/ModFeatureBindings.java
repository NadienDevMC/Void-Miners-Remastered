package nadiendev.voidminersremastered.init;

import nadiendev.voidminersremastered.config.FeatureConfig;

/** Links the content that existed before the expansion to its on/off switches. */
public final class ModFeatureBindings {
    private ModFeatureBindings() {}

    public static void bindBaseContent() {
        for (CrystalSet set : CrystalSet.sets()) {
            String key = "void_miner." + set.name;
            FeatureConfig.bind(set.CONTROLLER, key);
            FeatureConfig.bind(set.FRAME, key);
            FeatureConfig.bind(set.ENERGY_MOD, key);
            FeatureConfig.bind(set.SPEED_MOD, key);
            FeatureConfig.bind(set.ITEM_MOD, key);
        }
        for (SolarSet set : SolarSet.sets()) {
            String key = "solar_panel." + set.name;
            FeatureConfig.bind(set.CONTROLLER, key);
            FeatureConfig.bind(set.FRAME, key);
            FeatureConfig.bind(set.EFFICIENCY_MOD, key);
            FeatureConfig.bind(set.WEATHER_MOD, key);
            if (set.CRYSTAL != null) FeatureConfig.bind(set.CRYSTAL, key);
            FeatureConfig.bind(set.CRYSTAL_BLOCK, key);
        }
        FeatureConfig.bind(ModItems.STRUCTURE_BUILDER, "structure_builder");
        FeatureConfig.bind(ModItems.STRUCTURE_DECONSTRUCTOR, "structure_deconstructor");
        FeatureConfig.bind(ModItems.FACE_CONFIGURATOR, "face_configurator");
        FeatureConfig.bind(ModItems.STORAGE_UPGRADE_MK1, "storage_upgrades.mk1");
        FeatureConfig.bind(ModItems.STORAGE_UPGRADE_MK2, "storage_upgrades.mk2");
        FeatureConfig.bind(ModItems.STORAGE_UPGRADE_MK3, "storage_upgrades.mk3");
    }
}
