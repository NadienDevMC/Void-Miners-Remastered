package nadiendev.voidminersremastered.expansion.nanobot.block.entity;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotBeaconRegistry;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotEffect;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotBeaconBlock;
import nadiendev.voidminersremastered.expansion.nanobot.block.NanobotEffectModifierBlock;
import nadiendev.voidminersremastered.expansion.nanobot.energy.NanobotEnergyStorage;
import nadiendev.voidminersremastered.expansion.nanobot.multiblock.NanobotMultiblocks;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.util.MiscUtil;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockMatchResult;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockPattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import nadiendev.voidminersremastered.world.block.entity.StructureDeconstructable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Shared block entity of the Nanite Spire (area) and Nanite Tether (personal) controllers. */
public class NanobotBeaconBE extends BlockEntity implements StructureDeconstructable {
    public enum Status { WORKING, STRUCTURE_INCOMPLETE, NO_POWER, OVERHEATED, NO_OWNER, DISABLED }

    private final NanobotEnergyStorage energy = new NanobotEnergyStorage(1_000_000, this::setChanged);

    public boolean foundStructure = false;
    /** Offset from the controller to the centre column of the matched structure (synced for the beam). */
    private BlockPos centerOffset = BlockPos.ZERO;
    public boolean showStructure = false;
    public boolean working = false;

    private float heat = 0f;
    private int coolingPower = 0;
    private int checkStructureTTL = 0;
    private int lastConsumption = 0;
    private int effectiveRadius = 0;
    private Status status = Status.STRUCTURE_INCOMPLETE;

    @Nullable
    private UUID owner;
    private String ownerName = "";

    /** Number of modifier blocks of every effect found in the structure. */
    private final Map<NanobotEffect, Integer> modifierCounts = new EnumMap<>(NanobotEffect.class);
    private int nullModifiers = 0;

    public NanobotBeaconBE(BlockPos pos, BlockState state) {
        super(NanobotContent.BEACON_BE.get(), pos, state);
    }

    // ------------------------------------------------------------------ accessors

    @Nullable
    public NanobotBeaconBlock beaconBlock() {
        return getBlockState().getBlock() instanceof NanobotBeaconBlock block ? block : null;
    }

    public NanobotEnergyStorage getEnergyStorage() {
        return energy;
    }

    public void setOwner(UUID owner, String name) {
        this.owner = owner;
        this.ownerName = name;
        setChanged();
    }

    @Nullable
    public Identifier getStructure() {
        NanobotBeaconBlock block = beaconBlock();
        return block == null ? null : block.structureId();
    }

    public int getBeamColor() {
        NanobotBeaconBlock block = beaconBlock();
        return block == null ? 0xFFFFFFFF : MiscUtil.colorMap.getOrDefault(block.tier, 0xFFFFFFFF);
    }

    public Status getStatus() {
        return status;
    }

    public float getHeat() {
        return heat;
    }

    /** Energy given to the owner's gear by wireless charging (taken from this beacon's buffer). */
    public int drainForCharging(int amount) {
        return energy.drain(amount);
    }

    public void toggleShowStructure() {
        showStructure = !showStructure;
        sync();
    }

    // ------------------------------------------------------------------ logic

    public void serverTick() {
        if (level == null || level.isClientSide()) return;
        NanobotBeaconBlock block = beaconBlock();
        if (block == null) return;

        NanobotConfig cfg = NanobotConfig.get();
        NanobotConfig.BeaconTierConfig tierConfig = block.personal ? cfg.tether(block.tier) : cfg.spire(block.tier);

        if (!FeatureConfig.isEnabled(block.featureKey())) {
            status = Status.DISABLED;
            stop();
            return;
        }

        if (checkStructureTTL <= 0) {
            energy.setCapacity(tierConfig.energyCapacity());
            checkStructure(block);
            checkStructureTTL = 20;
        }
        checkStructureTTL--;

        if (!foundStructure) {
            status = Status.STRUCTURE_INCOMPLETE;
            heat = HeatApi.updateHeat(heat, block.machineId(), block.tier, false, coolingPower);
            stop();
            return;
        }

        if (showStructure) {
            showStructure = false;
            sync();
        }

        if (block.personal && owner == null) {
            status = Status.NO_OWNER;
            stop();
            return;
        }

        Map<NanobotEffect, Integer> levels = new EnumMap<>(NanobotEffect.class);
        int activeModifiers = 0;
        int tierCap = tierConfig.maxEffectLevel();
        for (Map.Entry<NanobotEffect, Integer> entry : modifierCounts.entrySet()) {
            NanobotEffect effect = entry.getKey();
            if (!FeatureConfig.isEnabled(effect.featureKey())) continue;
            activeModifiers += entry.getValue();
            int effectLevel = Math.min(entry.getValue(), Math.min(tierCap, cfg.effectCap(effect)));
            if (effectLevel > 0) levels.put(effect, effectLevel);
        }

        int base = block.personal ? cfg.TETHER_BASE_CONSUMPTION : cfg.SPIRE_BASE_CONSUMPTION;
        lastConsumption = (int) Math.min(Integer.MAX_VALUE, base + (long) activeModifiers * cfg.CONSUMPTION_PER_MODIFIER);

        boolean paid = energy.consume(lastConsumption);
        heat = HeatApi.updateHeat(heat, block.machineId(), block.tier, paid, coolingPower);
        float efficiency = HeatApi.efficiency(heat, block.machineId());

        if (!paid) {
            status = Status.NO_POWER;
            stop();
            return;
        }
        if (efficiency <= 0f) {
            status = Status.OVERHEATED;
            stop();
            return;
        }

        status = Status.WORKING;
        effectiveRadius = block.personal ? 0 : Math.max(1, Math.round(tierConfig.radius() * Math.min(1f, efficiency)));
        long now = level.getServer() != null ? level.getServer().getTickCount() : level.getGameTime();
        NanobotBeaconRegistry.publish(new NanobotBeaconRegistry.ActiveBeacon(
                this, level.dimension(), worldPosition, beaconCenter(block), block.personal, owner, effectiveRadius, levels,
                now + NanobotBeaconRegistry.EXPIRY_TICKS));
        setWorking(true);
    }

    /** Direction the controller's front points to (the structure extends behind it). */
    public Direction getFacing() {
        return getBlockState().hasProperty(NanobotBeaconBlock.FACING) ? getBlockState().getValue(NanobotBeaconBlock.FACING) : Direction.NORTH;
    }

    /** Offset from the controller to the structure's centre column (from the matched blocks, so any build direction works). */
    public BlockPos getCenterOffset() {
        return centerOffset;
    }

    private BlockPos beaconCenter(NanobotBeaconBlock block) {
        return worldPosition.offset(centerOffset);
    }

    /** Horizontal centre of the matched blocks (the structure is symmetric around its centre column), relative to the controller. */
    private BlockPos boundsCenter(List<BlockInWorld> blocks) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockInWorld block : blocks) {
            BlockPos pos = block.getPos();
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        return new BlockPos((minX + maxX) / 2 - worldPosition.getX(), 0, (minZ + maxZ) / 2 - worldPosition.getZ());
    }

    private void stop() {
        if (level != null) NanobotBeaconRegistry.remove(level.dimension(), worldPosition);
        setWorking(false);
    }

    private void setWorking(boolean value) {
        if (working != value) {
            working = value;
            sync();
        }
    }

    @Override
    public List<BlockPos> structurePositions() {
        NanobotBeaconBlock block = beaconBlock();
        if (level == null || block == null) return List.of();
        MultiBlockMatchResult result = NanobotMultiblocks.match(level, worldPosition, block);
        return result == null ? List.of() : StructureDeconstructable.positionsOf(result.blocks(), worldPosition);
    }

    private void checkStructure(NanobotBeaconBlock block) {
        boolean before = foundStructure;
        foundStructure = false;
        modifierCounts.clear();
        nullModifiers = 0;
        coolingPower = 0;

        if (level != null) {
            MultiBlockMatchResult result = NanobotMultiblocks.match(level, worldPosition, block);

            if (result != null) {
                foundStructure = true;
                centerOffset = boundsCenter(result.blocks());
                for (BlockInWorld blockInWorld : result.blocks()) {
                    Block found = blockInWorld.getState().getBlock();
                    if (found instanceof NanobotEffectModifierBlock modifier) {
                        modifierCounts.merge(modifier.effect, 1, Integer::sum);
                    } else if (found == ModBlocks.NULL_MOD.get()) {
                        nullModifiers++;
                    }
                }
                coolingPower = HeatApi.coolingPower(result.blocks());
            }
        }

        if (before != foundStructure) sync();
    }

    // ------------------------------------------------------------------ tooltip

    public List<Component> getInteractionTooltip() {
        List<Component> tooltip = new ArrayList<>();
        NanobotBeaconBlock block = beaconBlock();
        if (block == null) return tooltip;

        tooltip.add(Component.literal("═══ ").withStyle(ChatFormatting.GRAY)
                .append(block.getName().copy().withStyle(style -> style.withBold(true)))
                .append(Component.literal(" ═══").withStyle(ChatFormatting.GRAY)));

        MutableComponent statusLine = Component.translatable("tooltip.voidminersremastered.controller.status.status").withStyle(ChatFormatting.GOLD);
        switch (status) {
            case WORKING -> statusLine.append(Component.translatable("tooltip.voidminersremastered.controller.status.working").withStyle(ChatFormatting.GREEN));
            case STRUCTURE_INCOMPLETE -> statusLine.append(Component.translatable("tooltip.voidminersremastered.controller.status.structure_incomplete").withStyle(ChatFormatting.RED));
            case NO_POWER -> statusLine.append(Component.translatable("tooltip.voidminersremastered.nanite_beacon.status.no_power").withStyle(ChatFormatting.RED));
            case OVERHEATED -> statusLine.append(Component.translatable("tooltip.voidminersremastered.nanite_beacon.status.overheated").withStyle(ChatFormatting.RED));
            case NO_OWNER -> statusLine.append(Component.translatable("tooltip.voidminersremastered.nanite_beacon.status.no_owner").withStyle(ChatFormatting.RED));
            case DISABLED -> statusLine.append(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
        }
        tooltip.add(statusLine);

        if (status == Status.STRUCTURE_INCOMPLETE) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.structure_not_found").withStyle(ChatFormatting.YELLOW));
            List<List<List<BlockState>>> structure = MiscUtil.structureMap.get(block.structureId().toString());
            if (structure != null) {
                MiscUtil.getNeededBlocks(structure).forEach((name, count) -> tooltip.add(Component.literal("• ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal(name.contains("Null") ? "Modifier" : name).withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(String.valueOf(count)).withStyle(ChatFormatting.RED))));
            }
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.show_structure").withStyle(ChatFormatting.GRAY));
            return tooltip;
        }

        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.energy")
                .append(Component.literal(String.format("§f%,d §7/ §f%,d FE", energy.getEnergyStored(), energy.getMaxEnergyStored()))));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.usage", String.format("%,d", lastConsumption)).withStyle(ChatFormatting.YELLOW));

        if (block.personal) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.owner",
                    owner == null ? "-" : ownerName).withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.radius", effectiveRadius).withStyle(ChatFormatting.AQUA));
        }

        NanobotConfig cfg = NanobotConfig.get();
        NanobotConfig.BeaconTierConfig tierConfig = block.personal ? cfg.tether(block.tier) : cfg.spire(block.tier);
        if (modifierCounts.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.no_effects").withStyle(ChatFormatting.GRAY));
        }
        modifierCounts.forEach((effect, count) -> {
            boolean enabled = FeatureConfig.isEnabled(effect.featureKey());
            int effectLevel = Math.min(count, Math.min(tierConfig.maxEffectLevel(), cfg.effectCap(effect)));
            MutableComponent line = Component.literal("• ").withStyle(ChatFormatting.GRAY)
                    .append(Component.translatable("nanobot_effect.voidminersremastered." + effect.id).withStyle(enabled ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" " + toRoman(effectLevel)).withStyle(ChatFormatting.GREEN));
            if (count > effectLevel) {
                line.append(Component.translatable("tooltip.voidminersremastered.nanite_beacon.capped", count).withStyle(ChatFormatting.RED));
            }
            if (!enabled) {
                line.append(Component.literal(" ").append(Component.translatable("tooltip.voidminersremastered.feature_disabled")).withStyle(ChatFormatting.RED));
            }
            tooltip.add(line);
        });
        if (nullModifiers > 0) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.nanite_beacon.null_modifiers", nullModifiers).withStyle(ChatFormatting.GRAY));
        }

        HeatApi.appendTooltip(heat, coolingPower, tooltip);
        return tooltip;
    }

    public static String toRoman(int value) {
        return switch (value) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> String.valueOf(value);
        };
    }

    // ------------------------------------------------------------------ lifecycle / sync

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) NanobotBeaconRegistry.remove(level.dimension(), worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide()) NanobotBeaconRegistry.remove(level.dimension(), worldPosition);
        super.onChunkUnloaded();
    }

    private void sync() {
        if (level != null && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput data = output.child(VoidMinersRemastered.MODID);
        data.putInt("energy", energy.getEnergyStored());
        data.putFloat("heat", heat);
        data.putBoolean("foundStructure", foundStructure);
        data.putBoolean("showStructure", showStructure);
        data.putBoolean("working", working);
        data.putInt("centerX", centerOffset.getX());
        data.putInt("centerZ", centerOffset.getZ());
        if (owner != null) {
            data.store("owner", UUIDUtil.CODEC, owner);
            data.putString("ownerName", ownerName);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        Optional<ValueInput> maybeData = input.child(VoidMinersRemastered.MODID);
        if (maybeData.isEmpty()) return;
        ValueInput data = maybeData.get();

        data.getInt("energy").ifPresent(stored -> {
            // capacity is applied again on the first tick; load with a large buffer so nothing is lost
            energy.setCapacity(Integer.MAX_VALUE);
            energy.setEnergy(stored);
        });
        heat = data.getFloatOr("heat", 0f);
        foundStructure = data.getBooleanOr("foundStructure", false);
        showStructure = data.getBooleanOr("showStructure", false);
        working = data.getBooleanOr("working", false);
        centerOffset = new BlockPos(data.getIntOr("centerX", 0), 0, data.getIntOr("centerZ", 0));
        data.read("owner", UUIDUtil.CODEC).ifPresent(loaded -> {
            owner = loaded;
            ownerName = data.getStringOr("ownerName", "");
        });
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // saveAdditional now takes a ValueOutput; vanilla's bridge builds the CompoundTag for the client sync.
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
