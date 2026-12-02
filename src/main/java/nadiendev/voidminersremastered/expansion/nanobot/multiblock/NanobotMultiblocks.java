package nadiendev.voidminersremastered.expansion.nanobot.multiblock;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotModule;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotEffectModifierBlock;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.util.MiscUtil;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockAislePatternBuilder;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockManager;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockMatchResult;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Structures of the Nanite Spire and Nanite Tether (generated per tier).
 * <p>
 * Three layers. The controller is the centre of the MIDDLE layer, between the glass panels of the bottom layer and
 * the cap of the top layer; the other cells of that layer are air except the four corner frames, so the controller is
 * reachable from all four sides. The structure is centred on the controller, so it matches in all four rotations.
 * Tier 1 (5x5), layers top to bottom:
 * <pre>
 * top        middle     bottom (tier 3 also fills the M above and below the center)
 * F . . . F  F . . . F  F F F F F
 * . . . . .  . . . . .  F G G G F
 * . . X . .  . . * . .  F M G M F
 * . . . . .  . . . . .  F G G G F
 * F . . . F  F . . . F  F F F F F
 * </pre>
 * F = tier frame, X = glass panel (spire) / structure panel (tether), G = glass panel,
 * M = modifier slot, * = controller. Size grows with the tier (5x5, 7x7, 9x9) and so does the number of slots.
 */
public final class NanobotMultiblocks {
    public static final MultiBlockManager MANAGER = new MultiBlockManager(VoidMinersRemastered.MODID);

    /** Modifier slots per tier (same order as VoidMinersRemastered.TIERS). */
    public static final int[] SLOTS = {2, 4, 4, 6, 8, 8, 12, 16, 20};

    private static boolean initialized = false;

    private NanobotMultiblocks() {}

    public static int size(int tierIndex) {
        return tierIndex < 3 ? 5 : tierIndex < 6 ? 7 : 9;
    }

    public static int slots(String tier) {
        int index = VoidMinersRemastered.TIERS.indexOf(tier);
        return index < 0 ? 0 : SLOTS[Math.min(index, SLOTS.length - 1)];
    }

    /** Blocks accepted in a modifier slot: the nanobot_modifiers tag, any nanite effect modifier and the null modifier. */
    public static boolean isSlotBlock(BlockState state) {
        return state.is(NanobotModule.NANOBOT_MODIFIERS)
                || state.getBlock() instanceof NanobotEffectModifierBlock
                || state.is(ModBlocks.NULL_MOD.get());
    }

    // ------------------------------------------------------------------ orientation helpers

    /**
     * Offset from the controller of cell (layer, row, col) of the structure grid (layers top first, as stored in
     * MiscUtil.structureMap). The controller is the centre of the middle layer.
     */
    public static BlockPos cellOffset(List<List<List<BlockState>>> grid, int layer, int row, int col) {
        int rows = grid.getFirst().size();
        return new BlockPos(row - rows / 2, grid.size() / 2 - layer, col - rows / 2);
    }

    /** Matches the structure of the controller in the four horizontal rotations; null when it is incomplete. */
    @Nullable
    public static MultiBlockMatchResult match(Level level, BlockPos controllerPos, NanobotBeaconBlock block) {
        MultiBlockPattern pattern = MANAGER.getStructure(block.structureId());
        if (pattern == null) return null;
        for (Rotation rotation : Rotation.values()) {
            MultiBlockMatchResult result = pattern.matchesWithResult(level, controllerPos, rotation);
            if (result != null) return result;
        }
        return null;
    }

    // ------------------------------------------------------------------ registration

    public static void init() {
        if (initialized) return;
        initialized = true;

        List<String> tiers = VoidMinersRemastered.TIERS;
        for (int i = 0; i < tiers.size(); i++) {
            String tier = tiers.get(i);
            CrystalSet set = crystalSet(tier);
            if (set == null) continue;
            register(NanobotContent.SPIRES.get(tier).get(), set, i);
            register(NanobotContent.TETHERS.get(tier).get(), set, i);
        }
        VoidMinersRemastered.LOGGER.info("Nanite beacon multiblocks initialized.");
    }

    private static CrystalSet crystalSet(String tier) {
        for (CrystalSet set : CrystalSet.sets()) {
            if (set != null && set.name.equals(tier)) return set;
        }
        return null;
    }

    private static void register(NanobotBeaconBlock controller, CrystalSet set, int tierIndex) {
        int n = size(tierIndex);
        int half = n / 2;
        int slotCount = SLOTS[Math.min(tierIndex, SLOTS.length - 1)];

        char[][] bottom = new char[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                boolean border = r == 0 || c == 0 || r == n - 1 || c == n - 1;
                bottom[r][c] = border ? 'F' : 'G';
            }
        }
        List<int[]> order = slotOrder(half - 1);
        for (int k = 0; k < Math.min(slotCount, order.size()); k++) {
            int[] offset = order.get(k);
            bottom[half + offset[0]][half + offset[1]] = 'M';
        }

        char[][] middle = emptyLayer(n);
        char[][] top = emptyLayer(n);
        for (char[][] layer : List.of(middle, top)) {
            layer[0][0] = 'F';
            layer[0][n - 1] = 'F';
            layer[n - 1][0] = 'F';
            layer[n - 1][n - 1] = 'F';
        }
        middle[half][half] = '*'; // the controller takes the place of the old crystal block
        top[half][half] = 'X';

        // aisles go from the top layer to the bottom one (same format as SolarMultiblocks)
        List<List<String>> layers = List.of(toRows(top), toRows(middle), toRows(bottom));

        Block frame = set.FRAME.get();
        Block cap = controller.personal ? ModBlocks.STRUCTURE_PANEL.get() : ModBlocks.GLASS_PANEL.get();
        Block glass = ModBlocks.GLASS_PANEL.get();

        Map<Character, Predicate<BlockInWorld>> lookup = new HashMap<>();
        lookup.put('*', b -> b.getState().is(controller));
        lookup.put('F', b -> b.getState().is(frame));
        lookup.put('X', b -> b.getState().is(cap));
        lookup.put('G', b -> b.getState().is(glass));
        lookup.put('M', b -> isSlotBlock(b.getState()));

        Map<Character, Supplier<BlockState>> provider = new HashMap<>();
        provider.put('F', frame::defaultBlockState);
        provider.put('X', cap::defaultBlockState);
        provider.put('G', glass::defaultBlockState);
        provider.put('M', () -> ModBlocks.NULL_MOD.get().defaultBlockState());

        String id = controller.structureId().getPath();
        MultiBlockAislePatternBuilder builder = MultiBlockAislePatternBuilder.start();
        List<List<List<BlockState>>> states = new ArrayList<>();
        for (List<String> rows : layers) {
            builder.aisle(rows.toArray(new String[0]));
            List<List<BlockState>> layerStates = new ArrayList<>();
            for (String row : rows) {
                List<BlockState> rowStates = new ArrayList<>();
                for (int c = 0; c < row.length(); c++) {
                    // the controller itself is not placed by the structure builder / guide (it is already there)
                    Supplier<BlockState> supplier = provider.get(row.charAt(c));
                    rowStates.add(supplier == null ? Blocks.AIR.defaultBlockState() : supplier.get());
                }
                layerStates.add(rowStates);
            }
            states.add(layerStates);
        }
        lookup.forEach(builder::where);

        MiscUtil.structureMap.put(controller.structureId().toString(), states);
        MANAGER.register(id, builder.build());
    }

    private static char[][] emptyLayer(int n) {
        char[][] layer = new char[n][n];
        for (char[] row : layer) Arrays.fill(row, ' ');
        return layer;
    }

    private static List<String> toRows(char[][] layer) {
        List<String> rows = new ArrayList<>();
        for (char[] row : layer) rows.add(new String(row));
        return rows;
    }

    /**
     * Interior offsets (excluding the center) ordered so that slots fill symmetrically:
     * inner ring first, straight sides before diagonals, opposite positions next to each other.
     */
    private static List<int[]> slotOrder(int maxRing) {
        List<int[]> offsets = new ArrayList<>();
        for (int dr = -maxRing; dr <= maxRing; dr++) {
            for (int dc = -maxRing; dc <= maxRing; dc++) {
                if (dr == 0 && dc == 0) continue;
                offsets.add(new int[]{dr, dc});
            }
        }
        offsets.sort(Comparator
                .comparingInt((int[] o) -> Math.max(Math.abs(o[0]), Math.abs(o[1])))
                .thenComparingInt(o -> Math.min(Math.abs(o[0]), Math.abs(o[1])))
                .thenComparingDouble(o -> {
                    double angle = Math.atan2(o[0], o[1]);
                    if (angle < 0) angle += Math.PI * 2;
                    return angle % Math.PI;
                })
                .thenComparingDouble(o -> Math.atan2(o[0], o[1])));
        return offsets;
    }
}
