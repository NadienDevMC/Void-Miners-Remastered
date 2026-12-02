package nadiendev.voidminersremastered.expansion.energy.block.entity;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyControllerBlock;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.common.LongEnergyBuffer;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyMultiblocks;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructure;
import nadiendev.voidminersremastered.expansion.energy.multiblock.StructurePorts;
import nadiendev.voidminersremastered.util.ColorUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import nadiendev.voidminersremastered.world.block.entity.StructureDeconstructable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;

/** Shared logic of the four tiered energy multiblocks: structure check, guide, heat, energy buffer, sync. */
public abstract class EnergyMultiblockBE extends BlockEntity implements StructureDeconstructable {
    public enum Status {
        WORKING, WAITING, POWER_FULL, STRUCTURE_INCOMPLETE, DISABLED;

        public String key() {
            return "tooltip.voidminers.energy.status." + name().toLowerCase();
        }
    }

    protected final MachineKind kind;
    protected final String tier;
    protected final LongEnergyBuffer energy;

    public boolean foundStructure = false;
    public boolean showStructure = false;
    protected Status status = Status.STRUCTURE_INCOMPLETE;
    protected float heat = 0f;
    protected int coolingPower = 0;
    protected List<BlockInWorld> matched = List.of();
    protected long lastOutput = 0;
    private int checkTimer = 0;

    /** One exterior face of a part block: the face of {@code pos} that touches a block outside the structure. */
    public record PortFace(BlockPos pos, Direction dir) {}

    /** Part blocks (everything but the controller) of the formed structure. */
    protected Set<BlockPos> portPositions = Set.of();
    protected List<PortFace> exteriorFaces = List.of();

    protected EnergyMultiblockBE(BlockEntityType<?> type, BlockPos pos, BlockState state, long maxReceive, long maxExtract) {
        super(type, pos, state);
        if (state.getBlock() instanceof EnergyControllerBlock controller) {
            this.kind = controller.getKind();
            this.tier = controller.getTier();
        } else {
            this.kind = MachineKind.TEMPEST_COLLECTOR;
            this.tier = VoidMinersRemastered.TIERS.getFirst();
        }
        this.energy = new LongEnergyBuffer(0, maxReceive, maxExtract, this::setChanged);
        this.energy.setCapacity(configCapacity());
    }

    /** Capacity from the config for this machine and tier. */
    protected abstract long configCapacity();

    /** Runs every server tick while the structure is complete and the feature is enabled. */
    protected abstract void work();

    /** Machine specific lines of the interaction tooltip (after energy). */
    protected abstract void addDetails(List<Component> tooltip);

    /** Sneak + right-click (or Face Configurator) on a face of the built structure. */
    public abstract void configureFace(Direction face, Player player);

    /** Energy capability for a side (null = internal). */
    public abstract IEnergyStorage getEnergy(@Nullable Direction side);

    protected void onStructureChecked() {}

    public MachineKind getKind() {
        return kind;
    }

    public String getTier() {
        return tier;
    }

    public int tierIndex() {
        return EnergyUtil.tierIndex(tier);
    }

    public String featureKey() {
        return kind.featureKey(tier);
    }

    @Nullable
    public EnergyStructure structure() {
        return EnergyMultiblocks.get(kind, tier);
    }

    public LongEnergyBuffer getBuffer() {
        return energy;
    }

    public float getHeat() {
        return heat;
    }

    public Status getStatus() {
        return status;
    }

    public long getLastOutput() {
        return lastOutput;
    }

    // ------------------------------------------------------------------ tick
    public void serverTick() {
        if (level == null || level.isClientSide) return;

        boolean wasFound = foundStructure;
        boolean wasShown = showStructure;

        if (!FeatureConfig.isEnabled(featureKey())) {
            status = Status.DISABLED;
            lastOutput = 0;
            return;
        }

        energy.setCapacity(configCapacity());

        if (--checkTimer <= 0) {
            checkTimer = Math.max(1, EnergyConfig.get().structureCheckInterval);
            checkStructure();
        }

        if (!foundStructure) {
            status = Status.STRUCTURE_INCOMPLETE;
            lastOutput = 0;
            heat = HeatApi.updateHeat(heat, kind.id, tier, false, 0);
        } else {
            showStructure = false;
            work();
        }

        if (wasFound != foundStructure || wasShown != showStructure) sync();
    }

    public void checkStructure() {
        if (level == null) return;
        EnergyStructure structure = structure();
        List<BlockInWorld> result = structure == null ? null : structure.match(level, worldPosition, fixedRotation());
        foundStructure = result != null;
        matched = result == null ? List.of() : result;
        coolingPower = HeatApi.coolingPower(matched);
        updatePorts();
        onStructureChecked();
    }

    private void updatePorts() {
        Set<BlockPos> parts = new HashSet<>();
        for (BlockInWorld block : matched) {
            if (!block.getPos().equals(worldPosition)) parts.add(block.getPos().immutable());
        }
        List<PortFace> faces = new ArrayList<>();
        for (BlockPos part : parts) {
            for (Direction direction : Direction.values()) {
                BlockPos next = part.relative(direction);
                if (!parts.contains(next) && !next.equals(worldPosition)) faces.add(new PortFace(part, direction));
            }
        }
        portPositions = parts;
        exteriorFaces = faces;
        if (level != null && !level.isClientSide) {
            if (parts.isEmpty()) StructurePorts.release(level, worldPosition);
            else StructurePorts.claim(level, worldPosition, parts);
        }
    }

    /** Rotation forced by the controller facing, or null when the structure may be built in any of the four. */
    @Nullable
    protected Rotation fixedRotation() {
        return null;
    }

    /** Rotation used by the builder, the ghost guide and the missing-blocks list. */
    public Rotation structureRotation() {
        Rotation fixed = fixedRotation();
        return fixed != null ? fixed : Rotation.NONE;
    }

    public boolean ownsPort(BlockPos part) {
        return foundStructure && portPositions.contains(part);
    }

    /** Energy storage exposed by a part block on one of its faces (null = closed), see StructurePorts. */
    @Nullable
    public IEnergyStorage portEnergy(BlockPos part, Direction side) {
        if (!foundStructure || !portPositions.contains(part) || !FeatureConfig.isEnabled(featureKey())) return null;
        BlockPos next = part.relative(side);
        if (portPositions.contains(next) || next.equals(worldPosition)) return null;
        return getPortEnergy(side);
    }

    /** What a part face exposes: by default the same as the controller faces. */
    @Nullable
    protected IEnergyStorage getPortEnergy(Direction side) {
        return getEnergy(side);
    }

    /** Neighbours re-query the capability of every part (face configuration changed). */
    protected void invalidatePorts() {
        if (level != null && !level.isClientSide) StructurePorts.invalidate(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) StructurePorts.release(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public List<BlockPos> structurePositions() {
        EnergyStructure structure = structure();
        if (level == null || structure == null) return List.of();
        List<BlockInWorld> result = structure.match(level, worldPosition, fixedRotation());
        return result == null ? List.of() : StructureDeconstructable.positionsOf(result, worldPosition);
    }

    public void toggleShowStructure() {
        showStructure = !showStructure;
        sync();
    }

    protected void sync() {
        if (level != null && !level.isClientSide) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ tooltip
    public List<Component> getInteractionTooltip() {
        List<Component> tooltip = new ArrayList<>();
        ColorUtil color = ColorUtil.getColorForCrystal(tier);
        tooltip.add(Component.literal("═══ ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal((EnergyUtil.tierDisplayName(tier) + " " + kind.nameEn).toUpperCase())
                        .withColor(color.getTextColor().getValue()))
                .append(Component.literal(" ═══").withStyle(ChatFormatting.GRAY)));

        MutableComponent statusLine = Component.translatable("tooltip.voidminers.controller.status.status").withStyle(ChatFormatting.GOLD);
        ChatFormatting statusColor = switch (status) {
            case WORKING -> ChatFormatting.GREEN;
            case WAITING, POWER_FULL -> ChatFormatting.YELLOW;
            default -> ChatFormatting.RED;
        };
        statusLine.append(Component.translatable(status.key()).withStyle(statusColor));
        tooltip.add(statusLine);

        if (status == Status.STRUCTURE_INCOMPLETE && level != null) {
            tooltip.add(Component.translatable("tooltip.voidminers.energy.missing").withStyle(ChatFormatting.YELLOW));
            EnergyStructure structure = structure();
            if (structure != null) {
                for (Map.Entry<Component, Integer> entry : structure.missing(level, worldPosition, structureRotation()).entrySet()) {
                    tooltip.add(Component.literal("• ").withStyle(ChatFormatting.GRAY)
                            .append(entry.getKey().copy().withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(String.valueOf(entry.getValue())).withStyle(ChatFormatting.RED)));
                }
            }
            return tooltip;
        }
        if (status == Status.DISABLED) return tooltip;

        tooltip.add(Component.translatable("tooltip.voidminers.controller.energy")
                .append(Component.literal(String.format("%s §f%s §7/ §f%s",
                        EnergyUtil.bar(energy.getLongEnergy(), energy.getLongCapacity()),
                        EnergyUtil.format(energy.getLongEnergy()),
                        EnergyUtil.format(energy.getLongCapacity())))));

        addDetails(tooltip);

        if (kind.generator) {
            HeatApi.appendTooltip(heat, coolingPower, tooltip);
        }
        return tooltip;
    }

    // ------------------------------------------------------------------ nbt / sync
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = new CompoundTag();
        data.put("energy", energy.save());
        data.putFloat("heat", heat);
        data.putBoolean("foundStructure", foundStructure);
        data.putBoolean("showStructure", showStructure);
        saveExtra(data, registries);
        tag.put(VoidMinersRemastered.MODID, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag data = tag.getCompound(VoidMinersRemastered.MODID);
        if (data.isEmpty()) return;
        energy.load(data.getCompound("energy"));
        heat = data.getFloat("heat");
        foundStructure = data.getBoolean("foundStructure");
        showStructure = data.getBoolean("showStructure");
        loadExtra(data, registries);
    }

    protected void saveExtra(CompoundTag data, HolderLookup.Provider registries) {
        saveExtra(data);
    }

    protected void loadExtra(CompoundTag data, HolderLookup.Provider registries) {
        loadExtra(data);
    }

    protected void saveExtra(CompoundTag data) {}

    protected void loadExtra(CompoundTag data) {}

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
