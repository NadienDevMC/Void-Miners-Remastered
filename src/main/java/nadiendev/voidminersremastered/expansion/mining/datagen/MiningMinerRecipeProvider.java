package nadiendev.voidminersremastered.expansion.mining.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Output tables of the Void Quarry (kind "resource"), Void Grove ("botanic") and Void Reaper ("mob").
 * Written as JSON so items of other mods can be listed behind neoforge:mod_loaded conditions.
 * Every recipe also has voidminersremastered:feature_enabled for its miner family.
 */
public class MiningMinerRecipeProvider implements DataProvider {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";
    private static final String END = "minecraft:the_end";
    private static final String UMBRALINE = VoidMinersRemastered.MODID + ":umbraline_shard";

    private final PackOutput.PathProvider pathProvider;
    private final Map<Identifier, JsonObject> recipes = new LinkedHashMap<>();

    public MiningMinerRecipeProvider(PackOutput output) {
        this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    private void build() {
        resource();
        botanic();
        mob();
        botanicCompat();
    }

    // ------------------------------------------------------------------ Void Quarry

    private void resource() {
        MinerKind k = MinerKind.RESOURCE;
        // overworld
        add(k, OVERWORLD, 1, "minecraft:cobblestone", 20f);
        add(k, OVERWORLD, 1, "minecraft:stone", 16f);
        add(k, OVERWORLD, 1, "minecraft:gravel", 12f);
        add(k, OVERWORLD, 1, "minecraft:sand", 12f);
        add(k, OVERWORLD, 1, "minecraft:dirt", 10f);
        add(k, OVERWORLD, 1, "minecraft:andesite", 8f);
        add(k, OVERWORLD, 1, "minecraft:diorite", 8f);
        add(k, OVERWORLD, 1, "minecraft:granite", 8f);
        add(k, OVERWORLD, 1, "minecraft:clay", 4f);
        add(k, OVERWORLD, 1, "minecraft:flint", 4f);
        add(k, OVERWORLD, 1, UMBRALINE, 1.5f);
        add(k, OVERWORLD, 2, "minecraft:deepslate", 10f);
        add(k, OVERWORLD, 2, "minecraft:cobbled_deepslate", 10f);
        add(k, OVERWORLD, 2, "minecraft:tuff", 6f);
        add(k, OVERWORLD, 2, "minecraft:calcite", 4f);
        add(k, OVERWORLD, 2, "minecraft:red_sand", 6f);
        add(k, OVERWORLD, 2, "minecraft:mud", 3f);
        add(k, OVERWORLD, 2, "minecraft:terracotta", 4f);
        add(k, OVERWORLD, 3, "minecraft:obsidian", 3f);
        add(k, OVERWORLD, 3, "minecraft:dripstone_block", 4f);
        add(k, OVERWORLD, 3, "minecraft:ice", 4f);
        add(k, OVERWORLD, 3, "minecraft:packed_ice", 3f);
        add(k, OVERWORLD, 3, "minecraft:snow_block", 4f);
        add(k, OVERWORLD, 4, "minecraft:amethyst_shard", 3f);
        add(k, OVERWORLD, 4, "minecraft:blue_ice", 1f);
        add(k, OVERWORLD, 4, "minecraft:smooth_basalt", 2f);
        add(k, OVERWORLD, 5, "minecraft:crying_obsidian", 1f);
        add(k, OVERWORLD, 5, UMBRALINE, 2f);
        add(k, OVERWORLD, 7, UMBRALINE, 3f);
        // nether
        add(k, NETHER, 1, "minecraft:netherrack", 20f);
        add(k, NETHER, 1, "minecraft:soul_sand", 8f);
        add(k, NETHER, 1, "minecraft:soul_soil", 8f);
        add(k, NETHER, 1, "minecraft:blackstone", 10f);
        add(k, NETHER, 1, "minecraft:basalt", 10f);
        add(k, NETHER, 1, "minecraft:gravel", 4f);
        add(k, NETHER, 1, UMBRALINE, 1f);
        add(k, NETHER, 2, "minecraft:magma_block", 4f);
        add(k, NETHER, 2, "minecraft:glowstone", 3f);
        add(k, NETHER, 3, "minecraft:obsidian", 2f);
        add(k, NETHER, 4, "minecraft:crying_obsidian", 1f);
        // end
        add(k, END, 1, "minecraft:end_stone", 24f);
        add(k, END, 1, "minecraft:obsidian", 4f);
        add(k, END, 1, UMBRALINE, 2f);
        add(k, END, 2, "minecraft:purpur_block", 4f);
        add(k, END, 5, UMBRALINE, 3f);
    }

    // ------------------------------------------------------------------ Void Grove

    private void botanic() {
        MinerKind k = MinerKind.BOTANIC;
        String[] tier1 = {
                "oak_log:12", "birch_log:10", "spruce_log:10", "oak_leaves:6", "birch_leaves:4", "spruce_leaves:4",
                "oak_sapling:4", "birch_sapling:3", "spruce_sapling:3", "wheat_seeds:8", "wheat:4", "dandelion:4", "poppy:4",
                "sugar_cane:5", "bamboo:4", "kelp:4", "pumpkin:3", "melon_slice:4", "carrot:3", "potato:3",
                "beetroot_seeds:3", "apple:2", "vine:3", "lily_pad:2", "brown_mushroom:2", "red_mushroom:2", "cactus:3",
                "short_grass:3", "fern:2"
        };
        String[] tier2 = {
                "jungle_log:8", "acacia_log:8", "dark_oak_log:8", "mangrove_log:6", "cherry_log:6",
                "jungle_sapling:2", "acacia_sapling:2", "dark_oak_sapling:2", "mangrove_propagule:2", "cherry_sapling:2",
                "blue_orchid:2", "allium:2", "azure_bluet:2", "red_tulip:2", "orange_tulip:2", "white_tulip:2", "pink_tulip:2",
                "oxeye_daisy:2", "cornflower:2", "lily_of_the_valley:2", "cocoa_beans:3", "sweet_berries:3", "glow_berries:2",
                "moss_block:3", "pink_petals:2"
        };
        String[] tier3 = {
                "sunflower:2", "lilac:2", "rose_bush:2", "peony:2", "torchflower_seeds:1", "pitcher_pod:1", "spore_blossom:1",
                "azalea:2", "flowering_azalea:1", "big_dripleaf:1", "glow_lichen:2", "sea_pickle:2",
                "red_dye:2", "yellow_dye:2", "blue_dye:2", "white_dye:2", "green_dye:2", "brown_dye:2", "black_dye:2"
        };
        String[] tier5 = {"golden_carrot:0.5", "wither_rose:0.3", "honeycomb:1"};
        addAll(k, OVERWORLD, 1, tier1);
        addAll(k, OVERWORLD, 2, tier2);
        addAll(k, OVERWORLD, 3, tier3);
        addAll(k, OVERWORLD, 5, tier5);

        addAll(k, NETHER, 1, new String[]{
                "crimson_stem:10", "warped_stem:10", "crimson_fungus:3", "warped_fungus:3", "nether_wart:6",
                "weeping_vines:3", "twisting_vines:3", "crimson_roots:2", "warped_roots:2"});
        addAll(k, NETHER, 2, new String[]{"shroomlight:2", "nether_wart_block:3", "warped_wart_block:3"});
        addAll(k, NETHER, 5, new String[]{"wither_rose:0.5"});

        addAll(k, END, 1, new String[]{"chorus_fruit:10"});
        addAll(k, END, 3, new String[]{"chorus_flower:2"});
    }

    // ------------------------------------------------------------------ Void Reaper

    private void mob() {
        MinerKind k = MinerKind.MOB;
        addAll(k, OVERWORLD, 1, new String[]{
                "rotten_flesh:16", "bone:14", "string:12", "spider_eye:6", "gunpowder:8", "arrow:6", "feather:8",
                "leather:6", "beef:4", "porkchop:4", "chicken:4", "mutton:3", "white_wool:4", "egg:4", "ink_sac:4", "slime_ball:3"});
        addAll(k, OVERWORLD, 2, new String[]{
                "ender_pearl:4", "phantom_membrane:2", "glow_ink_sac:2", "rabbit_hide:3", "rabbit_foot:1", "turtle_scute:1",
                "armadillo_scute:2", "cod:3", "salmon:3"});
        addAll(k, OVERWORLD, 3, new String[]{
                "iron_ingot:3", "experience_bottle:2", "prismarine_shard:3", "prismarine_crystals:2", "nautilus_shell:1"});
        addAll(k, OVERWORLD, 4, new String[]{"emerald:2", "saddle:1", "name_tag:1", "breeze_rod:1"});
        addAll(k, OVERWORLD, 5, new String[]{"totem_of_undying:0.5", "goat_horn:0.5"});
        addAll(k, OVERWORLD, 6, new String[]{"trident:0.3", "heavy_core:0.1"});
        addAll(k, OVERWORLD, 9, new String[]{"nether_star:0.25"});

        addAll(k, NETHER, 1, new String[]{
                "gold_nugget:10", "rotten_flesh:8", "bone:8", "coal:4", "leather:4", "porkchop:4", "string:4", "magma_cream:5"});
        addAll(k, NETHER, 2, new String[]{"blaze_rod:6", "ghast_tear:2", "gold_ingot:2"});
        addAll(k, NETHER, 5, new String[]{"wither_skeleton_skull:0.5"});
        addAll(k, NETHER, 9, new String[]{"nether_star:1"});

        addAll(k, END, 1, new String[]{"ender_pearl:16"});
        addAll(k, END, 4, new String[]{"shulker_shell:3"});
        addAll(k, END, 6, new String[]{"dragon_breath:1"});
        addAll(k, END, 8, new String[]{"elytra:0.1", "dragon_head:0.1"});
        addAll(k, END, 9, new String[]{"nether_star:0.5"});
    }

    // ------------------------------------------------------------------ Void Grove: other mods

    private void botanicCompat() {
        MinerKind k = MinerKind.BOTANIC;
        for (String item : new String[]{"cabbage_seeds:3", "tomato_seeds:3", "rice:3", "onion:3"}) {
            String[] parts = item.split(":");
            add(k, OVERWORLD, 2, "farmersdelight:" + parts[0], Float.parseFloat(parts[1]));
        }
        for (String color : new String[]{"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"}) {
            add(k, OVERWORLD, 3, "botania:" + color + "_mystical_flower", 1f);
        }
        for (String log : new String[]{"fir_log", "redwood_log", "mahogany_log", "jacaranda_log", "willow_log",
                "magic_log", "palm_log", "dead_log", "umbran_log"}) {
            add(k, OVERWORLD, 2, "biomesoplenty:" + log, 4f);
        }
        add(k, NETHER, 2, "biomesoplenty:hellbark_log", 4f);
        add(k, OVERWORLD, 3, "mysticalagriculture:inferium_essence", 2f);
    }

    // ------------------------------------------------------------------ helpers

    private void addAll(MinerKind kind, String dimension, int tier, String[] entries) {
        for (String entry : entries) {
            int split = entry.lastIndexOf(':');
            add(kind, dimension, tier, "minecraft:" + entry.substring(0, split), Float.parseFloat(entry.substring(split + 1)));
        }
    }

    private void add(MinerKind kind, String dimension, int tier, String item, float weight) {
        Identifier itemId = Identifier.parse(item);
        Identifier dimensionId = Identifier.parse(dimension);

        // vanilla and own items must exist in this Minecraft version (items of other mods are checked at load time)
        boolean known = itemId.getNamespace().equals("minecraft") || itemId.getNamespace().equals(VoidMinersRemastered.MODID);
        if (known && !BuiltInRegistries.ITEM.containsKey(itemId)) {
            throw new IllegalStateException("Unknown item " + itemId + " in the mining output tables");
        }

        JsonArray conditions = new JsonArray();
        conditions.add(feature(kind.featureRoot));
        if (item.equals(UMBRALINE)) conditions.add(feature("umbraline"));

        Set<String> mods = new LinkedHashSet<>();
        if (!itemId.getNamespace().equals("minecraft") && !itemId.getNamespace().equals(VoidMinersRemastered.MODID)) mods.add(itemId.getNamespace());
        if (!dimensionId.getNamespace().equals("minecraft")) mods.add(dimensionId.getNamespace());
        for (String mod : mods) {
            JsonObject condition = new JsonObject();
            condition.addProperty("type", "neoforge:mod_loaded");
            condition.addProperty("modid", mod);
            conditions.add(condition);
        }

        JsonObject stack = new JsonObject();
        stack.addProperty("count", 1);
        stack.addProperty("id", itemId.toString());

        JsonObject output = new JsonObject();
        output.add("stack", stack);
        output.addProperty("weight", weight);

        JsonObject json = new JsonObject();
        json.add("neoforge:conditions", conditions);
        json.addProperty("type", VoidMinersRemastered.MODID + ":miner");
        json.addProperty("kind", kind.id);
        json.addProperty("dimension", dimensionId.toString());
        json.addProperty("minTier", tier);
        json.add("output", output);

        Identifier id = Identifier.fromNamespaceAndPath(VoidMinersRemastered.MODID,
                kind.id + "/" + dimensionId.getPath() + "/tier" + tier + "/" + itemId.getNamespace() + "/" + itemId.getPath());
        if (recipes.put(id, json) != null) {
            throw new IllegalStateException("Duplicate miner recipe " + id);
        }
    }

    private static JsonObject feature(String key) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", VoidMinersRemastered.MODID + ":feature_enabled");
        condition.addProperty("feature", key);
        return condition;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        recipes.clear();
        build();
        List<CompletableFuture<?>> futures = new ArrayList<>();
        recipes.forEach((id, json) -> futures.add(DataProvider.saveStable(output, json, pathProvider.json(id))));
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Void Miners mining expansion miner outputs";
    }
}
