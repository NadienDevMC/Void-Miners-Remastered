package nadiendev.voidminersremastered.expansion.mining.laser;

import nadiendev.voidminersremastered.expansion.mining.MiningContent;
import nadiendev.voidminersremastered.world.block.entity.MinerControllerBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the Void Resourceful Laser. All the logic is the Void Miner logic ({@link MinerControllerBE});
 * the outputs are the union of the recipe kinds of the installed kind modifiers.
 */
public class VoidResourcefulLaserBE extends MinerControllerBE {
    public VoidResourcefulLaserBE(BlockPos pos, BlockState state) {
        super(MiningContent.LASER_BE.get(), pos, state);
    }
}
