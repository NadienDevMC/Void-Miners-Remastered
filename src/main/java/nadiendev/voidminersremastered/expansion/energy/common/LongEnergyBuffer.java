package nadiendev.voidminersremastered.expansion.energy.common;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * FE storage with a long capacity (the int view of the energy handler is clamped to Integer.MAX_VALUE).
 * maxReceive / maxExtract are per call; 0 disables that direction for external callers.
 * Transaction aware ({@link EnergyHandler}): changes made through insert/extract roll back with their transaction.
 */
public class LongEnergyBuffer implements EnergyHandler {
    private long energy;
    private long capacity;
    private long maxReceive;
    private long maxExtract;
    private final Runnable onChanged;
    private final Journal journal = new Journal();

    private final class Journal extends SnapshotJournal<Long> {
        @Override
        protected Long createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            energy = snapshot;
        }

        @Override
        protected void onRootCommit(Long originalState) {
            changed();
        }
    }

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

    // ------------------------------------------------------------------ EnergyHandler
    @Override
    public long getAmountAsLong() {
        return energy;
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int insert(int toReceive, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(toReceive);
        if (toReceive <= 0 || !canReceive()) return 0;
        long accepted = Math.min(Math.min(toReceive, maxReceive), getFreeSpace());
        if (accepted > 0) {
            journal.updateSnapshots(transaction);
            energy += accepted;
        }
        return (int) accepted;
    }

    @Override
    public int extract(int toExtract, TransactionContext transaction) {
        TransferPreconditions.checkNonNegative(toExtract);
        if (toExtract <= 0 || !canExtract()) return 0;
        long extracted = Math.min(Math.min(toExtract, maxExtract), energy);
        if (extracted > 0) {
            journal.updateSnapshots(transaction);
            energy -= extracted;
        }
        return (int) extracted;
    }

    public boolean canExtract() {
        return maxExtract > 0;
    }

    public boolean canReceive() {
        return maxReceive > 0;
    }

    // ------------------------------------------------------------------ nbt (same layout as 1.21.1: a child "energy" with a long "energy")
    public void save(ValueOutput output) {
        output.putLong("energy", energy);
    }

    public void load(ValueInput input) {
        // capacity comes from the config, so only the stored amount is read
        energy = Math.max(0, input.getLongOr("energy", 0L));
        if (capacity > 0 && energy > capacity) energy = capacity;
    }

    /** A sided view that can block one direction (used for configurable faces). */
    public EnergyHandler view(boolean allowInput, boolean allowOutput) {
        LongEnergyBuffer buffer = this;
        return new EnergyHandler() {
            @Override
            public long getAmountAsLong() {
                return buffer.getAmountAsLong();
            }

            @Override
            public long getCapacityAsLong() {
                return buffer.getCapacityAsLong();
            }

            @Override
            public int insert(int amount, TransactionContext transaction) {
                return allowInput ? buffer.insert(amount, transaction) : 0;
            }

            @Override
            public int extract(int amount, TransactionContext transaction) {
                return allowOutput ? buffer.extract(amount, transaction) : 0;
            }
        };
    }
}
