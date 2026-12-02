package nadiendev.voidminersremastered.expansion.energy.block;

/**
 * The tiered multiblocks of the energy module (Tempest Collector and Void Battery). The id is also the feature key and the HeatApi machine id.
 */
public enum MachineKind {
    TEMPEST_COLLECTOR("tempest_collector", "Tempest Collector", "Colector de Tempestades", true),
    VOID_RESERVOIR("void_reservoir", "Void Battery", "Void Battery", false);

    public final String id;
    public final String nameEn;
    public final String nameEs;
    public final boolean generator;

    MachineKind(String id, String nameEn, String nameEs, boolean generator) {
        this.id = id;
        this.nameEn = nameEn;
        this.nameEs = nameEs;
        this.generator = generator;
    }

    public String featureKey(String tier) {
        return id + "." + tier;
    }

    public String blockId(String tier) {
        return tier + "_" + id;
    }
}
