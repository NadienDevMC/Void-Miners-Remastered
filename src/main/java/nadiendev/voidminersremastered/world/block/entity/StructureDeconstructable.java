package nadiendev.voidminersremastered.world.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;

import java.util.ArrayList;
import java.util.List;

/** A multiblock controller that can tell which blocks make up its structure (used by the Structure Deconstructor). */
public interface StructureDeconstructable {
    /** Absolute positions of every matched structure block, excluding the controller; empty when the structure is not complete. */
    List<BlockPos> structurePositions();

    /** Converts a match result into positions, leaving out the controller itself. */
    static List<BlockPos> positionsOf(List<BlockInWorld> blocks, BlockPos controller) {
        List<BlockPos> positions = new ArrayList<>(blocks.size());
        for (BlockInWorld block : blocks) {
            BlockPos pos = block.getPos();
            if (!pos.equals(controller)) positions.add(pos.immutable());
        }
        return positions;
    }
}
