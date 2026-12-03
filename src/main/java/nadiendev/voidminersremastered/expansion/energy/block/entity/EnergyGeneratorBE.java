package nadiendev.voidminersremastered.expansion.energy.block.entity;

import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Generator multiblock: produces FE every tick (scaled by heat) and pushes it to the neighbours of the controller. */
public abstract class EnergyGeneratorBE extends EnergyMultiblockBE {
    @Nullable
    protected Direction exportSide = null;

    protected EnergyGeneratorBE(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0, Long.MAX_VALUE);
    }

    /** FE per tick before the heat penalty (0 when there is no source right now). */
    protected abstract long baseGenerationPerTick();

    @Override
    protected void work() {
        long base = baseGenerationPerTick();
        boolean working = base > 0 && !energy.isFull();
        heat = HeatApi.updateHeat(heat, kind.id, tier, working, coolingPower);

        if (working) {
            long produced = Math.max(1, (long) (base * HeatApi.efficiency(heat, kind.id)));
            energy.addEnergy(produced);
            lastOutput = produced;
            status = Status.WORKING;
        } else {
            lastOutput = 0;
            status = base <= 0 ? Status.WAITING : Status.POWER_FULL;
        }

        pushEnergy();
    }

    protected void pushEnergy() {
        if (level == null || energy.getLongEnergy() <= 0) return;
        for (Direction direction : exportSide == null ? Direction.values() : new Direction[]{exportSide}) {
            if (energy.getLongEnergy() <= 0) break;
            EnergyUtil.pushTo(level, worldPosition, direction, energy, Long.MAX_VALUE);
        }
        // every exterior face of the structure that is allowed by the export setting
        for (PortFace face : exteriorFaces) {
            if (energy.getLongEnergy() <= 0) break;
            if (exportSide != null && exportSide != face.dir()) continue;
            EnergyUtil.pushTo(level, face.pos(), face.dir(), energy, Long.MAX_VALUE);
        }
    }

    @Override
    public void configureFace(Direction face, Player player) {
        exportSide = exportSide == face ? null : face;
        sync();
        invalidatePorts();
        EnergyUtil.message(player, exportSide == null
                ? Component.translatable("client_message.voidminersremastered.export.all_sides")
                : Component.translatable("client_message.voidminersremastered.export.enabled",
                        Component.translatable("tooltip.voidminersremastered.controller.export.side." + exportSide.getName())), true);
    }

    @Override
    public EnergyHandler getEnergy(@Nullable Direction side) {
        return energy;
    }

    /** Part faces only extract, on the configured export side (all sides by default). */
    @Nullable
    @Override
    protected EnergyHandler getPortEnergy(Direction side) {
        return exportSide == null || exportSide == side ? energy : null;
    }

    @Override
    protected void addDetails(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.generation").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(EnergyUtil.format(lastOutput) + "/t").withStyle(ChatFormatting.WHITE)));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.export").withStyle(ChatFormatting.AQUA)
                .append(exportSide == null
                        ? Component.translatable("tooltip.voidminersremastered.controller.export.all_sides").withStyle(ChatFormatting.WHITE)
                        : Component.translatable("tooltip.voidminersremastered.controller.export.side." + exportSide.getName()).withStyle(ChatFormatting.WHITE)));
        addGeneratorDetails(tooltip);
    }

    protected void addGeneratorDetails(List<Component> tooltip) {}

    @Override
    protected void saveExtra(ValueOutput data) {
        if (exportSide != null) data.putString("exportSide", exportSide.getName());
    }

    @Override
    protected void loadExtra(ValueInput data) {
        exportSide = data.getString("exportSide").map(Direction::byName).orElse(null);
    }
}
