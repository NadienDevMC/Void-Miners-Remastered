package nadiendev.voidminersremastered.expansion.mining;

/**
 * Miner families. {@link #ORE} is the original Void Miner and {@link #LASER} the Void Resourceful Laser.
 * {@link #RESOURCE}, {@link #BOTANIC} and {@link #MOB} are the recipe kinds a Void Resourceful Laser mines,
 * chosen by the Stone / Botanic / Mob Drops kind modifiers installed in its structure.
 * <p>
 * {@link #id} is the value of the {@code kind} field of {@code voidminersremastered:miner} recipes.
 */
public enum MinerKind {
    ORE("ore", "void_miner", "miner_", "_miner", "void_miner", null),
    LASER("laser", "resourceful_laser", "laser_", "_void_resourceful_laser", "void_resourceful_laser", null),
    RESOURCE("resource", "resourceful_laser.modifier.stone", "", "", "void_resourceful_laser", "stone_modifier"),
    BOTANIC("botanic", "resourceful_laser.modifier.botanic", "", "", "void_resourceful_laser", "botanic_modifier"),
    MOB("mob", "resourceful_laser.modifier.mob", "", "", "void_resourceful_laser", "mob_drops_modifier");

    /** The recipe kinds selected by kind modifiers. */
    public static final MinerKind[] MODIFIER_KINDS = {RESOURCE, BOTANIC, MOB};

    /** Recipe "kind" value (LASER has none of its own). */
    public final String id;
    /** Key in voidminers-features.json5 (controller root for ORE/LASER, modifier switch for the kinds). */
    public final String featureRoot;
    /** Structure id prefix ("laser_" + tier). */
    public final String structurePrefix;
    /** Controller block id suffix (tier + suffix). */
    public final String blockSuffix;
    /** Machine id passed to HeatApi. */
    public final String heatId;
    /** Block id of the kind modifier (null for ORE/LASER). */
    public final String modifierId;

    MinerKind(String id, String featureRoot, String structurePrefix, String blockSuffix, String heatId, String modifierId) {
        this.id = id;
        this.featureRoot = featureRoot;
        this.structurePrefix = structurePrefix;
        this.blockSuffix = blockSuffix;
        this.heatId = heatId;
        this.modifierId = modifierId;
    }

    public String featureKey(String tier) {
        return featureRoot + "." + tier;
    }

    public String structurePath(String tier) {
        return structurePrefix + tier;
    }

    public String blockId(String tier) {
        return tier + blockSuffix;
    }

    public static MinerKind byId(String id) {
        for (MinerKind kind : values()) {
            if (kind.id.equals(id)) return kind;
        }
        return ORE;
    }
}
