package nadiendev.voidminersremastered.expansion.energy.event;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.block.entity.EnergyMultiblockBE;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;
import nadiendev.voidminersremastered.expansion.energy.multiblock.StructurePorts;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlockEntities;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.SolarSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public final class EnergyCapabilities {
    private EnergyCapabilities() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, EnergyBlockEntities.TEMPEST_COLLECTOR.get(), (be, side) -> be.getEnergy(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, EnergyBlockEntities.VOID_RESERVOIR.get(), (be, side) -> be.getEnergy(side));

        // every part block of a formed structure exposes the controller's energy on its exterior faces
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, EnergyCapabilities::partCapability, partBlocks());
    }

    /** Frames, glass, modifiers, cooling vents and the module's own parts: everything that can be inside a structure. */
    private static Block[] partBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (CrystalSet set : CrystalSet.sets()) blocks.add(set.FRAME.get());
        for (SolarSet set : SolarSet.sets()) blocks.add(set.FRAME.get());
        blocks.add(ModBlocks.GLASS_PANEL.get());
        blocks.add(ModBlocks.NULL_MOD.get());
        blocks.add(EnergyBlocks.STORM_CONDUIT.get());
        blocks.add(EnergyBlocks.STORM_SPIRE.get());
        blocks.add(EnergyBlocks.VOID_CELL.get());
        EnergyBlocks.RAINFALL_CONDENSERS.values().forEach(holder -> blocks.add(holder.get()));
        EnergyBlocks.ION_SIPHONS.values().forEach(holder -> blocks.add(holder.get()));
        for (CoolingBlock.Grade grade : CoolingBlock.Grade.values()) blocks.add(EnergyBlocks.COOLANT_VENTS.get(grade).get());
        return blocks.toArray(new Block[0]);
    }

    @Nullable
    private static IEnergyStorage partCapability(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (side == null || level.isClientSide) return null;
        BlockPos owner = StructurePorts.ownerOf(level, pos);
        if (owner == null || !level.isLoaded(owner)) return null;
        if (!(level.getBlockEntity(owner) instanceof EnergyMultiblockBE controller)) return null;
        return controller.portEnergy(pos, side);
    }
}
