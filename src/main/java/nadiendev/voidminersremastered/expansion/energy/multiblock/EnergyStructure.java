package nadiendev.voidminersremastered.expansion.energy.multiblock;

import nadiendev.voidminersremastered.util.MiscUtil;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockAislePatternBuilder;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockMatchResult;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One multiblock shape. Aisles are listed top to bottom (same convention as MultiBlockAislePatternBuilder),
 * each aisle is a list of rows (x) whose characters are columns (z). '*' is the controller.
 * The structure is matched with the shared MultiBlockPattern and also stored in MiscUtil.structureMap.
 */
public final class EnergyStructure {
    public static final char CONTROLLER = '*';
    public static final char SLOT = 'M';
    public static final char LAVA = 'L';

    public record Part(char key, BlockPos offset) {}

    private final ResourceLocation id;
    private final List<List<String>> aisles;
    private final Map<Character, Predicate<BlockState>> predicates;
    private final Map<Character, Supplier<BlockState>> states;
    private final List<Part> parts = new ArrayList<>();
    private MultiBlockPattern pattern;

    public EnergyStructure(ResourceLocation id, List<List<String>> aisles,
                           Map<Character, Predicate<BlockState>> predicates,
                           Map<Character, Supplier<BlockState>> states) {
        this.id = id;
        this.aisles = aisles;
        this.predicates = predicates;
        this.states = states;
        computeParts();
    }

    private void computeParts() {
        List<List<String>> bottomUp = new ArrayList<>(aisles);
        Collections.reverse(bottomUp);

        int cAisle = -1, cRow = -1, cCol = -1;
        for (int a = 0; a < bottomUp.size() && cAisle == -1; a++) {
            List<String> rows = bottomUp.get(a);
            for (int r = 0; r < rows.size() && cAisle == -1; r++) {
                int c = rows.get(r).indexOf(CONTROLLER);
                if (c != -1) {
                    cAisle = a;
                    cRow = r;
                    cCol = c;
                }
            }
        }
        if (cAisle == -1) throw new IllegalArgumentException("Structure " + id + " has no controller");

        for (int a = 0; a < bottomUp.size(); a++) {
            List<String> rows = bottomUp.get(a);
            for (int r = 0; r < rows.size(); r++) {
                String row = rows.get(r);
                for (int c = 0; c < row.length(); c++) {
                    char key = row.charAt(c);
                    if (predicates.containsKey(key)) {
                        parts.add(new Part(key, new BlockPos(r - cRow, a - cAisle, c - cCol)));
                    }
                }
            }
        }
    }

    public ResourceLocation id() {
        return id;
    }

    public List<Part> parts() {
        return parts;
    }

    public boolean accepts(char key, @Nullable BlockState state) {
        Predicate<BlockState> predicate = predicates.get(key);
        return state != null && predicate != null && predicate.test(state);
    }

    public BlockState stateFor(char key) {
        Supplier<BlockState> supplier = states.get(key);
        return supplier == null ? Blocks.AIR.defaultBlockState() : supplier.get();
    }

    public MultiBlockPattern pattern() {
        if (pattern == null) {
            MultiBlockAislePatternBuilder builder = MultiBlockAislePatternBuilder.start();
            for (List<String> aisle : aisles) builder.aisle(aisle.toArray(new String[0]));
            predicates.forEach((key, predicate) -> builder.where(key, block -> {
                BlockState state = block.getState();
                return state != null && predicate.test(state);
            }));
            pattern = builder.build();
        }
        return pattern;
    }

    /** Matched blocks, or null when the structure is incomplete. */
    @Nullable
    public List<BlockInWorld> match(Level level, BlockPos controller) {
        return match(level, controller, null);
    }

    /** Matches only the given rotation (structures that depend on the controller facing), or every rotation when null. */
    @Nullable
    public List<BlockInWorld> match(Level level, BlockPos controller, @Nullable Rotation fixed) {
        MultiBlockMatchResult result = null;
        for (Rotation rotation : fixed != null ? new Rotation[]{fixed} : Rotation.values()) {
            result = pattern().matchesWithResult(level, controller, rotation);
            if (result != null) break;
        }
        return result == null ? null : result.blocks();
    }

    /** Blocks still missing (unrotated layout), grouped by display name. */
    public Map<Component, Integer> missing(Level level, BlockPos controller) {
        return missing(level, controller, Rotation.NONE);
    }

    public Map<Component, Integer> missing(Level level, BlockPos controller, Rotation rotation) {
        Map<Character, Integer> counts = new LinkedHashMap<>();
        for (Part part : parts) {
            if (part.key() == CONTROLLER) continue;
            if (!accepts(part.key(), level.getBlockState(controller.offset(part.offset().rotate(rotation))))) {
                counts.merge(part.key(), 1, Integer::sum);
            }
        }
        Map<Component, Integer> named = new LinkedHashMap<>();
        counts.forEach((key, count) -> named.put(displayName(key), count));
        return named;
    }

    public Component displayName(char key) {
        if (key == SLOT) return Component.translatable("tooltip.voidminers.energy.slot");
        if (key == LAVA) return Component.translatable("block.minecraft.lava");
        return stateFor(key).getBlock().getName();
    }

    /** Stores the shape in MiscUtil.structureMap (aisles -> rows -> blocks), like the miner/solar structures. */
    public void registerGuide() {
        List<List<List<BlockState>>> grid = new ArrayList<>();
        for (List<String> aisle : aisles) {
            List<List<BlockState>> rows = new ArrayList<>();
            for (String row : aisle) {
                List<BlockState> line = new ArrayList<>();
                for (int i = 0; i < row.length(); i++) {
                    char key = row.charAt(i);
                    line.add(key == ' ' || key == CONTROLLER ? Blocks.AIR.defaultBlockState() : stateFor(key));
                }
                rows.add(line);
            }
            grid.add(rows);
        }
        MiscUtil.structureMap.put(id.toString(), grid);
    }
}
