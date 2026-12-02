package nadiendev.voidminersremastered.expansion.energy.registry;

import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.block.entity.TempestCollectorBE;
import nadiendev.voidminersremastered.expansion.energy.block.entity.VoidReservoirBE;
import nadiendev.voidminersremastered.init.ModBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class EnergyBlockEntities {
    private EnergyBlockEntities() {}

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TempestCollectorBE>> TEMPEST_COLLECTOR =
            ModBlockEntities.BLOCK_ENTITIES.register("tempest_collector",
                    () -> BlockEntityType.Builder.of(TempestCollectorBE::new,
                            EnergyBlocks.controllerBlocks(MachineKind.TEMPEST_COLLECTOR)).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VoidReservoirBE>> VOID_RESERVOIR =
            ModBlockEntities.BLOCK_ENTITIES.register("void_reservoir",
                    () -> BlockEntityType.Builder.of(VoidReservoirBE::new,
                            EnergyBlocks.controllerBlocks(MachineKind.VOID_RESERVOIR)).build(null));

    public static void init() {}
}
