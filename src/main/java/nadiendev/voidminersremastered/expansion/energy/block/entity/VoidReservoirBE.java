package nadiendev.voidminersremastered.expansion.energy.block.entity;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyControllerBlock;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyMultiblocks;
import net.minecraft.world.level.block.Rotation;
import nadiendev.voidminersremastered.expansion.energy.common.WirelessCharger;
import nadiendev.voidminersremastered.expansion.energy.event.BatteryChunkLoader;
import nadiendev.voidminersremastered.expansion.energy.item.WirelessCardItem;
import nadiendev.voidminersremastered.expansion.energy.menu.VoidBatteryMenu;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructure;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Multiblock battery (Void Battery). Each face of the controller has an I/O mode (cycled with the Face Configurator,
 * sneak + right-click, or the GUI): INPUT accepts FE, OUTPUT pushes FE out every tick, BOTH is passive in/out,
 * NONE is closed. It also charges the energy items of the players that opted in (wireless charging), with two
 * upgrade cards (infinite range, dimensional) that can also keep its chunk loaded.
 * The GUI reads its values through {@link #menuData()} (longs split in 16-bit chunks).
 */
public class VoidReservoirBE extends EnergyMultiblockBE {
    public static final String WIRELESS_FEATURE = "wireless";

    public enum FaceMode {
        INPUT(true, false), OUTPUT(false, true), BOTH(true, true), NONE(false, false);

        public final boolean in;
        public final boolean out;

        FaceMode(boolean in, boolean out) {
            this.in = in;
            this.out = out;
        }

        public FaceMode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public String key() {
            return "tooltip.voidminers.energy.face." + name().toLowerCase();
        }
    }

    private static final int WINDOW = 20;

    private final Map<Direction, FaceMode> faces = new EnumMap<>(Direction.class);
    private final long[] deltas = new long[WINDOW];
    private int deltaIndex = 0;
    private long previousEnergy = -1;
    private long netFlow = 0;
    private long lastInput = 0;
    private int missingBlocks = 0;
    private int roundRobin = 0;

    private final Set<UUID> subscribers = new HashSet<>();
    private final LongSet forcedChunks = new LongOpenHashSet();
    private long wirelessAccum = 0;
    private int wirelessTicks = 0;
    private long wirelessOut = 0;

    private final ItemStackHandler cards = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof WirelessCardItem card
                    && card.getType() == (slot == 0 ? WirelessCardItem.Type.INFINITE_RANGE : WirelessCardItem.Type.DIMENSIONAL);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) {
                updateChunkLoading();
                sync();
            }
        }
    };

    public VoidReservoirBE(BlockPos pos, BlockState state) {
        super(EnergyBlockEntities.VOID_RESERVOIR.get(), pos, state, 0, 0);
        for (Direction direction : Direction.values()) {
            faces.put(direction, direction == Direction.DOWN ? FaceMode.OUTPUT : FaceMode.INPUT);
        }
        applyLimits();
    }

    private void applyLimits() {
        long transfer = EnergyConfig.get().reservoir(tier).maxTransferPerTick;
        energy.setLimits(transfer, transfer);
    }

    @Override
    protected long configCapacity() {
        return EnergyConfig.get().reservoir(tier).capacity;
    }

    /** The cube extends behind the controller: the rotation comes from its FACING (outward direction). */
    @Nullable
    @Override
    protected Rotation fixedRotation() {
        return EnergyMultiblocks.reservoirRotation(controllerFacing());
    }

    public Direction controllerFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(EnergyControllerBlock.FACING) ? state.getValue(EnergyControllerBlock.FACING) : Direction.NORTH;
    }

    public boolean isActive() {
        return foundStructure && status != Status.DISABLED;
    }

    public FaceMode getFaceMode(Direction face) {
        return faces.get(face);
    }

    public long getNetFlow() {
        return netFlow;
    }

    public ItemStackHandler getCards() {
        return cards;
    }

    // ------------------------------------------------------------------ wireless: players and cards
    public boolean isSubscribed(UUID player) {
        return subscribers.contains(player);
    }

    /** Flips the opt-in of one player. Returns the new state. */
    public boolean toggleSubscriber(UUID player) {
        boolean now = !subscribers.remove(player);
        if (now) subscribers.add(player);
        sync();
        return now;
    }

    public int subscriberCount() {
        return subscribers.size();
    }

    public boolean hasInfiniteCard() {
        return !cards.getStackInSlot(0).isEmpty() && FeatureConfig.isEnabled(WirelessCardItem.Type.INFINITE_RANGE.featureKey);
    }

    public boolean hasDimensionalCard() {
        return !cards.getStackInSlot(1).isEmpty() && FeatureConfig.isEnabled(WirelessCardItem.Type.DIMENSIONAL.featureKey);
    }

    private boolean hasAnyCard() {
        return !cards.getStackInSlot(0).isEmpty() || !cards.getStackInSlot(1).isEmpty();
    }

    /** True when this battery should keep its chunk(s) loaded. */
    public boolean wantsChunkLoading() {
        return EnergyConfig.get().cardsChunkLoad
                && FeatureConfig.isEnabled(WIRELESS_FEATURE)
                && FeatureConfig.isEnabled(featureKey())
                && foundStructure
                && (hasInfiniteCard() || hasDimensionalCard());
    }

    public boolean isChunkLoading() {
        return !forcedChunks.isEmpty();
    }

    /** Asks for or releases the chunk tickets according to {@link #wantsChunkLoading()} and the configured radius. */
    public void updateChunkLoading() {
        if (!(level instanceof ServerLevel serverLevel)) return;

        LongSet desired = new LongOpenHashSet();
        if (wantsChunkLoading()) {
            int radius = Math.max(0, EnergyConfig.get().cardsChunkLoadRadius);
            ChunkPos center = new ChunkPos(worldPosition);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) desired.add(ChunkPos.asLong(center.x + dx, center.z + dz));
            }
        }
        for (long chunk : new LongArrayList(forcedChunks)) {
            if (!desired.contains(chunk)) {
                BatteryChunkLoader.CONTROLLER.forceChunk(serverLevel, worldPosition, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), false, true);
                forcedChunks.remove(chunk);
            }
        }
        for (long chunk : desired) {
            if (!forcedChunks.contains(chunk)) {
                BatteryChunkLoader.CONTROLLER.forceChunk(serverLevel, worldPosition, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), true, true);
                forcedChunks.add(chunk);
            }
        }
    }

    /** Called by the block when it is broken: drops the cards and releases the tickets. */
    public void onBroken() {
        if (level == null || level.isClientSide) return;
        forcedChunks.clear();
        if (level instanceof ServerLevel serverLevel) {
            int radius = Math.max(0, EnergyConfig.get().cardsChunkLoadRadius) + 1;
            ChunkPos center = new ChunkPos(worldPosition);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BatteryChunkLoader.CONTROLLER.forceChunk(serverLevel, worldPosition, center.x + dx, center.z + dz, false, true);
                }
            }
        }
        for (int slot = 0; slot < cards.getSlots(); slot++) {
            ItemStack stack = cards.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack.copy());
                cards.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        if (status == Status.DISABLED) updateChunkLoading();
    }

    @Override
    protected void onStructureChecked() {
        missingBlocks = 0;
        if (!foundStructure && level != null) {
            EnergyStructure structure = structure();
            if (structure != null) {
                for (int count : structure.missing(level, worldPosition, structureRotation()).values()) missingBlocks += count;
            }
        }
        updateChunkLoading();
    }

    @Override
    protected void work() {
        applyLimits();

        long budget = EnergyConfig.get().reservoir(tier).maxTransferPerTick;
        long sent = pushOutputs(budget);

        long wireless = chargePlayers(Math.max(0, budget - sent));
        wirelessAccum += wireless;
        if (++wirelessTicks >= WINDOW) {
            wirelessOut = wirelessAccum / WINDOW;
            wirelessAccum = 0;
            wirelessTicks = 0;
        }

        lastOutput = sent + wireless;
        status = energy.isFull() ? Status.POWER_FULL : Status.WORKING;
        sampleFlow();
    }

    /** Pushes to the neighbours of every face set to OUTPUT (controller faces and exterior faces of the parts), shared evenly. */
    private long pushOutputs(long budget) {
        if (level == null || budget <= 0 || energy.getLongEnergy() <= 0) return 0;
        List<IEnergyStorage> receivers = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (faces.get(direction) != FaceMode.OUTPUT) continue;
            if (portPositions.contains(worldPosition.relative(direction))) continue;
            IEnergyStorage receiver = EnergyUtil.neighborReceiver(level, worldPosition, direction);
            if (receiver != null) receivers.add(receiver);
        }
        for (PortFace face : exteriorFaces) {
            if (faces.get(face.dir()) != FaceMode.OUTPUT) continue;
            IEnergyStorage receiver = EnergyUtil.neighborReceiver(level, face.pos(), face.dir());
            if (receiver != null) receivers.add(receiver);
        }
        if (receivers.isEmpty()) return 0;

        int count = receivers.size();
        long share = Math.max(1, budget / count);
        long sent = 0;
        int start = Math.floorMod(roundRobin++, count);
        for (int i = 0; i < count && sent < budget && energy.getLongEnergy() > 0; i++) {
            sent += EnergyUtil.send(energy, receivers.get((start + i) % count), Math.min(share, budget - sent));
        }
        for (int i = 0; i < count && sent < budget && energy.getLongEnergy() > 0; i++) {
            sent += EnergyUtil.send(energy, receivers.get((start + i) % count), budget - sent);
        }
        return sent;
    }

    /** Charges the opted-in players that are in range. Returns the FE used this tick. */
    private long chargePlayers(long budget) {
        if (budget <= 0 || subscribers.isEmpty() || energy.getLongEnergy() <= 0) return 0;
        if (!FeatureConfig.isEnabled(WIRELESS_FEATURE) || level == null || level.getServer() == null) return 0;

        boolean dimensional = hasDimensionalCard();
        boolean infinite = dimensional || hasInfiniteCard();
        int range = Math.max(0, EnergyConfig.get().wirelessBaseRangeChunks);

        long used = 0;
        for (UUID id : subscribers) {
            if (used >= budget || energy.getLongEnergy() <= 0) break;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null) continue;
            if (player.level() != level) {
                if (!dimensional) continue;
            } else if (!infinite) {
                int dx = Math.abs((player.getBlockX() >> 4) - (worldPosition.getX() >> 4));
                int dz = Math.abs((player.getBlockZ() >> 4) - (worldPosition.getZ() >> 4));
                if (Math.max(dx, dz) > range) continue;
            }
            used += WirelessCharger.charge(player, energy, budget - used);
        }
        return used;
    }

    /** Net FE/t averaged over the last 20 ticks. */
    private void sampleFlow() {
        long now = energy.getLongEnergy();
        if (previousEnergy < 0) previousEnergy = now;
        deltas[deltaIndex] = now - previousEnergy;
        deltaIndex = (deltaIndex + 1) % WINDOW;
        previousEnergy = now;
        long sum = 0;
        for (long delta : deltas) sum += delta;
        netFlow = sum / WINDOW;
        lastInput = Math.max(0, netFlow + lastOutput);
    }

    public void cycleFace(Direction face) {
        faces.put(face, faces.get(face).next());
        facesChanged();
    }

    public void setAllFaces(FaceMode mode) {
        for (Direction direction : Direction.values()) faces.put(direction, mode);
        facesChanged();
    }

    private void facesChanged() {
        sync();
        invalidatePorts();
        if (level != null) level.invalidateCapabilities(worldPosition);
    }

    @Override
    public void configureFace(Direction face, Player player) {
        cycleFace(face);
        player.displayClientMessage(Component.translatable("client_message.voidminers.energy.face",
                Component.translatable("tooltip.voidminers.controller.export.side." + face.getName()),
                Component.translatable(faces.get(face).key())), true);
    }

    @Override
    public IEnergyStorage getEnergy(@Nullable Direction side) {
        if (!isActive()) return energy.view(false, false);
        if (side == null) return energy;
        FaceMode mode = faces.get(side);
        return energy.view(mode.in, mode.out);
    }

    @Override
    protected void addDetails(List<Component> tooltip) {
        long transfer = EnergyConfig.get().reservoir(tier).maxTransferPerTick;
        tooltip.add(Component.translatable("tooltip.voidminers.energy.transfer", EnergyUtil.format(transfer) + "/t").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.voidminers.energy.io",
                EnergyUtil.format(lastInput) + "/t", EnergyUtil.format(lastOutput) + "/t").withStyle(ChatFormatting.GREEN));
        MutableComponent line = Component.translatable("tooltip.voidminers.energy.faces").withStyle(ChatFormatting.AQUA);
        for (Direction direction : Direction.values()) {
            line.append(Component.literal(" " + direction.getName().substring(0, 1).toUpperCase() + ":").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable(faces.get(direction).key()).withStyle(ChatFormatting.WHITE));
        }
        tooltip.add(line);
    }

    // ------------------------------------------------------------------ menu data
    /** Live values for the GUI. Layout is defined by the DATA_* constants of {@link VoidBatteryMenu}. */
    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= VoidBatteryMenu.DATA_ENERGY && index < VoidBatteryMenu.DATA_ENERGY + 4) {
                    return chunk(energy.getLongEnergy(), index - VoidBatteryMenu.DATA_ENERGY);
                }
                if (index >= VoidBatteryMenu.DATA_CAPACITY && index < VoidBatteryMenu.DATA_CAPACITY + 4) {
                    return chunk(energy.getLongCapacity(), index - VoidBatteryMenu.DATA_CAPACITY);
                }
                if (index >= VoidBatteryMenu.DATA_TRANSFER && index < VoidBatteryMenu.DATA_TRANSFER + 4) {
                    return chunk(EnergyConfig.get().reservoir(tier).maxTransferPerTick, index - VoidBatteryMenu.DATA_TRANSFER);
                }
                if (index >= VoidBatteryMenu.DATA_FLOW && index < VoidBatteryMenu.DATA_FLOW + 4) {
                    return chunk(netFlow, index - VoidBatteryMenu.DATA_FLOW);
                }
                if (index >= VoidBatteryMenu.DATA_WIRELESS_OUT && index < VoidBatteryMenu.DATA_WIRELESS_OUT + 4) {
                    return chunk(wirelessOut, index - VoidBatteryMenu.DATA_WIRELESS_OUT);
                }
                if (index >= VoidBatteryMenu.DATA_FACES && index < VoidBatteryMenu.DATA_FACES + 6) {
                    return faces.get(Direction.values()[index - VoidBatteryMenu.DATA_FACES]).ordinal();
                }
                return switch (index) {
                    case VoidBatteryMenu.DATA_FOUND -> foundStructure ? 1 : 0;
                    case VoidBatteryMenu.DATA_FACING -> controllerFacing().get2DDataValue();
                    case VoidBatteryMenu.DATA_MISSING -> Math.min(missingBlocks, 0x7FFF);
                    case VoidBatteryMenu.DATA_HEAT -> Math.round(heat * 10f);
                    case VoidBatteryMenu.DATA_COOLING -> Math.min(coolingPower, 0x7FFF);
                    case VoidBatteryMenu.DATA_STATUS -> status.ordinal();
                    case VoidBatteryMenu.DATA_TIER -> tierIndex();
                    case VoidBatteryMenu.DATA_SUBS_COUNT -> Math.min(subscribers.size(), 0x7FFF);
                    case VoidBatteryMenu.DATA_CHUNKLOAD -> isChunkLoading() ? 1 : 0;
                    case VoidBatteryMenu.DATA_RANGE -> Math.min(EnergyConfig.get().wirelessBaseRangeChunks, 0x7FFF);
                    case VoidBatteryMenu.DATA_WIRELESS_ENABLED -> FeatureConfig.isEnabled(WIRELESS_FEATURE) ? 1 : 0;
                    case VoidBatteryMenu.DATA_CARDS_CHUNKLOAD_CFG -> EnergyConfig.get().cardsChunkLoad ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return VoidBatteryMenu.DATA_COUNT;
            }
        };
    }

    private static int chunk(long value, int part) {
        return (int) ((value >>> (16 * part)) & 0xFFFFL);
    }

    // ------------------------------------------------------------------ nbt
    @Override
    protected void saveExtra(CompoundTag data, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        faces.forEach((direction, mode) -> tag.putString(direction.getName(), mode.name()));
        data.put("faces", tag);
        data.put("cards", cards.serializeNBT(registries));
        ListTag list = new ListTag();
        for (UUID id : subscribers) list.add(NbtUtils.createUUID(id));
        data.put("subscribers", list);
    }

    @Override
    protected void loadExtra(CompoundTag data, HolderLookup.Provider registries) {
        CompoundTag tag = data.getCompound("faces");
        for (Direction direction : Direction.values()) {
            if (!tag.contains(direction.getName())) continue;
            try {
                faces.put(direction, FaceMode.valueOf(tag.getString(direction.getName())));
            } catch (IllegalArgumentException ignored) {
                // unknown value, keep default
            }
        }
        if (data.contains("cards")) cards.deserializeNBT(registries, data.getCompound("cards"));
        subscribers.clear();
        for (Tag entry : data.getList("subscribers", Tag.TAG_INT_ARRAY)) {
            subscribers.add(NbtUtils.loadUUID(entry));
        }
    }
}
