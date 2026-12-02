package nadiendev.voidminersremastered.expansion.energy.multiblock;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.block.TempestModifierBlock;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.SolarSet;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Builds the 4 x 9 shapes of the energy multiblocks. Shapes are generated from the tier index:
 * the footprint grows every three tiers (3x3, 5x5, 7x7) and the height inside each band.
 */
public final class EnergyMultiblocks {
    private static final Map<MachineKind, Map<String, EnergyStructure>> STRUCTURES = new EnumMap<>(MachineKind.class);
    private static boolean initialized = false;

    /** Modifier slot count per tier index. */
    private static final int[] SLOTS = {0, 1, 2, 2, 4, 4, 6, 6, 8};

    private EnergyMultiblocks() {}

    public static synchronized void init() {
        if (initialized) return;
        for (MachineKind kind : MachineKind.values()) {
            Map<String, EnergyStructure> byTier = new LinkedHashMap<>();
            for (int i = 0; i < VoidMinersRemastered.TIERS.size(); i++) {
                String tier = VoidMinersRemastered.TIERS.get(i);
                EnergyStructure structure = create(kind, tier, i);
                structure.registerGuide();
                byTier.put(tier, structure);
            }
            STRUCTURES.put(kind, byTier);
        }
        initialized = true;
    }

    public static EnergyStructure get(MachineKind kind, String tier) {
        if (!initialized) init();
        Map<String, EnergyStructure> byTier = STRUCTURES.get(kind);
        return byTier == null ? null : byTier.get(tier);
    }

    public static ResourceLocation structureId(MachineKind kind, String tier) {
        return ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, kind.id + "_" + tier);
    }

    /** Height of the Storm Spire above the controller for a tempest collector tier. */
    public static int tempestSpireHeight(int tierIndex) {
        return TEMPEST_BASE_HEIGHT + tempestMast(tierIndex);
    }

    // ------------------------------------------------------------------ shapes
    private static EnergyStructure create(MachineKind kind, String tier, int index) {
        Map<Character, Predicate<BlockState>> predicates = new HashMap<>();
        Map<Character, Supplier<BlockState>> states = new HashMap<>();

        Block frameMiner = CrystalSet.sets().get(index).FRAME.get();
        Block frameSolar = SolarSet.sets().get(index).FRAME.get();
        Block controller = EnergyBlocks.controller(kind, tier).get();

        predicates.put(EnergyStructure.CONTROLLER, state -> state.is(controller));
        predicates.put('F', state -> state.is(frameMiner) || state.is(frameSolar));
        states.put('F', frameMiner::defaultBlockState);

        List<List<String>> aisles = switch (kind) {
            case TEMPEST_COLLECTOR -> {
                part(predicates, states, 'C', EnergyBlocks.STORM_CONDUIT.get());
                part(predicates, states, 'T', EnergyBlocks.STORM_SPIRE.get());
                slot(predicates, states, true);
                yield tempest(index);
            }
            case VOID_RESERVOIR -> {
                part(predicates, states, 'X', EnergyBlocks.VOID_CELL.get());
                part(predicates, states, 'G', ModBlocks.GLASS_PANEL.get());
                yield reservoir(index);
            }
        };

        return new EnergyStructure(structureId(kind, tier), aisles, predicates, states);
    }

    private static void part(Map<Character, Predicate<BlockState>> predicates, Map<Character, Supplier<BlockState>> states, char key, Block block) {
        predicates.put(key, state -> state.is(block));
        states.put(key, block::defaultBlockState);
    }

    /** Modifier slot: cooling vents, the empty Null Modifier and (tempest only) its own modifiers. */
    private static void slot(Map<Character, Predicate<BlockState>> predicates, Map<Character, Supplier<BlockState>> states, boolean tempestModifiers) {
        Block nullMod = ModBlocks.NULL_MOD.get();
        predicates.put(EnergyStructure.SLOT, state -> state.is(nullMod)
                || state.getBlock() instanceof CoolingBlock
                || (tempestModifiers && state.getBlock() instanceof TempestModifierBlock));
        states.put(EnergyStructure.SLOT, nullMod::defaultBlockState);
    }

    private static int radius(int index) {
        return index < 3 ? 1 : index < 6 ? 2 : 3;
    }

    private static char[][] layer(int size) {
        char[][] grid = new char[size][size];
        for (char[] row : grid) Arrays.fill(row, ' ');
        return grid;
    }

    private static void border(char[][] grid, char key) {
        int s = grid.length;
        for (int i = 0; i < s; i++) {
            grid[0][i] = key;
            grid[s - 1][i] = key;
            grid[i][0] = key;
            grid[i][s - 1] = key;
        }
    }

    private static void slots(char[][] grid, int count) {
        int s = grid.length;
        int c = s / 2;
        int[][] order = {{0, c}, {s - 1, c}, {c, 0}, {c, s - 1}, {0, 0}, {s - 1, s - 1}, {0, s - 1}, {s - 1, 0}};
        for (int i = 0; i < Math.min(count, order.length); i++) {
            grid[order[i][0]][order[i][1]] = EnergyStructure.SLOT;
        }
    }

    private static void corners(char[][] grid, char key) {
        int s = grid.length;
        grid[0][0] = key;
        grid[0][s - 1] = key;
        grid[s - 1][0] = key;
        grid[s - 1][s - 1] = key;
    }

    private static List<String> rows(char[][] grid) {
        List<String> rows = new ArrayList<>();
        for (char[] row : grid) rows.add(new String(row));
        return rows;
    }

    /** Layers are built bottom-up, the pattern wants them top-down. */
    private static List<List<String>> topDown(List<char[][]> bottomUp) {
        List<List<String>> aisles = new ArrayList<>();
        for (int i = bottomUp.size() - 1; i >= 0; i--) aisles.add(rows(bottomUp.get(i)));
        return aisles;
    }

    /** Height of the base (rings at the bottom and top, pillars between) of the Tempest Collector tower. */
    private static final int TEMPEST_BASE_HEIGHT = 5;

    /** Slot positions of a 3x3 ring, edge middles first, then corners: {row, col}. */
    private static final int[][] RING_SLOTS = {{0, 1}, {2, 1}, {1, 2}, {1, 0}, {0, 0}, {2, 2}, {0, 2}, {2, 0}};

    /**
     * Slim lightning tower: 3x3 base (tier frame rings at the bottom and the top, Storm Conduit pillars at the corners
     * and a Storm Conduit core between them), then a 1x1 Storm Conduit mast (height from the config) topped by the
     * Storm Spire. The controller replaces the middle block of one side of the bottom ring; modifier slots are placed
     * alternately on the top and bottom ring (edge middles first, then corners). The pattern is matched in all four
     * horizontal rotations around the controller.
     */
    private static List<List<String>> tempest(int index) {
        List<char[][]> layers = new ArrayList<>();

        char[][] bottom = layer(3);
        border(bottom, 'F');
        bottom[1][1] = 'C';
        bottom[1][0] = EnergyStructure.CONTROLLER;

        char[][] top = layer(3);
        border(top, 'F');
        top[1][1] = 'C';

        int slots = SLOTS[index];
        int bottomUsed = 0;
        int topUsed = 0;
        for (int i = 0; i < slots; i++) {
            boolean onTop = i % 2 == 0;
            char[][] ring = onTop ? top : bottom;
            int used = onTop ? topUsed : bottomUsed;
            while (used < RING_SLOTS.length) {
                int[] pos = RING_SLOTS[used++];
                if (ring[pos[0]][pos[1]] == 'F') {
                    ring[pos[0]][pos[1]] = EnergyStructure.SLOT;
                    break;
                }
            }
            if (onTop) topUsed = used;
            else bottomUsed = used;
        }

        layers.add(bottom);
        for (int y = 1; y < TEMPEST_BASE_HEIGHT - 1; y++) {
            char[][] pillars = layer(3);
            pillars[1][1] = 'C';
            pillars[0][0] = 'C';
            pillars[0][2] = 'C';
            pillars[2][0] = 'C';
            pillars[2][2] = 'C';
            layers.add(pillars);
        }
        layers.add(top);

        int mast = tempestMast(index);
        for (int y = 0; y < mast; y++) {
            char[][] level = layer(3);
            level[1][1] = 'C';
            layers.add(level);
        }

        char[][] tip = layer(3);
        tip[1][1] = 'T';
        layers.add(tip);
        return topDown(layers);
    }

    private static int tempestMast(int index) {
        return EnergyConfig.get().mastHeight(VoidMinersRemastered.TIERS.get(index));
    }

    /**
     * Battery cube (3x3x3 or 5x5x5): tier frames on the edges, glass panels on the faces, void cells inside. The controller
     * is the centre cell of the wall at row 0, in the second layer from the bottom (just above the bottom cap, as in the user world), so in the unrotated pattern it faces west
     * and the cube extends to the east; the rotation is taken from the controller FACING (outward direction).
     */
    private static List<List<String>> reservoir(int index) {
        int s = index < 4 ? 3 : 5;
        int r = s / 2;
        List<char[][]> layers = new ArrayList<>();

        for (int y = 0; y < s; y++) {
            char[][] level = layer(s);
            for (int x = 0; x < s; x++) {
                for (int z = 0; z < s; z++) {
                    int edges = (x == 0 || x == s - 1 ? 1 : 0) + (z == 0 || z == s - 1 ? 1 : 0) + (y == 0 || y == s - 1 ? 1 : 0);
                    level[x][z] = edges >= 2 ? 'F' : edges == 1 ? 'G' : 'X';
                }
            }
            if (y == 1) level[0][r] = EnergyStructure.CONTROLLER;
            layers.add(level);
        }
        return topDown(layers);
    }

    /** Direction the battery controller faces in the unrotated pattern (the cube extends the opposite way). */
    public static final Direction RESERVOIR_BASE_FACING = Direction.WEST;

    /** Rotation that turns the unrotated pattern so the controller faces {@code facing}. */
    public static Rotation reservoirRotation(Direction facing) {
        for (Rotation rotation : Rotation.values()) {
            if (rotation.rotate(RESERVOIR_BASE_FACING) == facing) return rotation;
        }
        return Rotation.NONE;
    }

    /** Tier index helper for other classes. */
    public static int index(String tier) {
        return EnergyUtil.tierIndex(tier);
    }
}
