package nadiendev.voidminersremastered.expansion.energy.common;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * FE storage with a long capacity (the int view of IEnergyStorage is clamped to Integer.MAX_VALUE).
 * maxReceive / maxExtract are per call; 0 disables that direction for external callers.
 */
public class LongEnergyBuffer implements IEnergyStorage {
    private long energy;
    private long capacity;
    private long maxReceive;
    private long maxExtract;
    private final Runnable onChanged;

    public LongEnergyBuffer(long capacity, long maxReceive, long maxExtract, Runnable onChanged) {
        this.capacity = Math.max(0, capacity);
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
        this.onChanged = onChanged;
    }

    public long getLongEnergy() {
        return energy;
    }

    public long getLongCapacity() {
        return capacity;
    }

    public long getFreeSpace() {
        return Math.max(0, capacity - energy);
    }

    public boolean isFull() {
        return energy >= capacity;
    }

    public void setCapacity(long capacity) {
        this.capacity = Math.max(0, capacity);
        if (energy > this.capacity) energy = this.capacity;
    }

    public void setLimits(long maxReceive, long maxExtract) {
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    /** Adds energy ignoring the receive limit. Returns what was added. */
    public long addEnergy(long amount) {
        if (amount <= 0) return 0;
        long added = Math.min(amount, getFreeSpace());
        if (added > 0) {
            energy += added;
            changed();
        }
        return added;
    }

    /** Removes energy ignoring the extract limit. Returns what was removed. */
    public long removeEnergy(long amount) {
        if (amount <= 0) return 0;
        long removed = Math.min(amount, energy);
        if (removed > 0) {
            energy -= removed;
            changed();
        }
        return removed;
    }

    public void setEnergy(long energy) {
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    private void changed() {
        if (onChanged != null) onChanged.run();
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (toReceive <= 0 || !canReceive()) return 0;
        long accepted = Math.min(Math.min(toReceive, maxReceive), getFreeSpace());
        if (!simulate && accepted > 0) {
            energy += accepted;
            changed();
        }
        return (int) accepted;
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (toExtract <= 0 || !canExtract()) return 0;
        long extracted = Math.min(Math.min(toExtract, maxExtract), energy);
        if (!simulate && extracted > 0) {
            energy -= extracted;
            changed();
        }
        return (int) extracted;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(energy, Integer.MAX_VALUE);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(capacity, Integer.MAX_VALUE);
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("energy", energy);
        return tag;
    }

    public void load(CompoundTag tag) {
        // capacity comes from the config, so only the stored amount is read
        energy = Math.max(0, tag.getLong("energy"));
        if (capacity > 0 && energy > capacity) energy = capacity;
    }

    /** A sided view that can block one direction (used for configurable faces). */
    public IEnergyStorage view(boolean allowInput, boolean allowOutput) {
        LongEnergyBuffer buffer = this;
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                return allowInput ? buffer.receiveEnergy(toReceive, simulate) : 0;
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return allowOutput ? buffer.extractEnergy(toExtract, simulate) : 0;
            }

            @Override
            public int getEnergyStored() {
                return buffer.getEnergyStored();
            }

            @Override
            public int getMaxEnergyStored() {
                return buffer.getMaxEnergyStored();
            }

            @Override
            public boolean canExtract() {
                return allowOutput && buffer.canExtract();
            }

            @Override
            public boolean canReceive() {
                return allowInput && buffer.canReceive();
            }
        };
    }
}
