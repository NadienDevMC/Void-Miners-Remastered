package nadiendev.voidminersremastered.expansion.nanobot.energy;

import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** Receive-only FE buffer of the nanite machines (cables push into it, the machine spends it internally). */
public class NanobotEnergyStorage extends SimpleEnergyHandler {
    private final Runnable onChanged;

    public NanobotEnergyStorage(int capacity, Runnable onChanged) {
        super(capacity, capacity, 0);
        this.onChanged = onChanged;
    }

    public int getEnergyStored() {
        return this.energy;
    }

    public int getMaxEnergyStored() {
        return this.capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = Math.max(0, capacity);
        this.maxInsert = this.capacity;
        if (this.energy > this.capacity) this.energy = this.capacity;
    }

    public void setEnergy(int energy) {
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    /** Removes energy internally (ignores maxExtract). Returns true if the full amount was available and removed. */
    public boolean consume(int amount) {
        if (amount <= 0) return true;
        if (energy < amount) return false;
        energy -= amount;
        onChanged.run();
        return true;
    }

    /** Removes up to {@code amount} and returns what was removed. */
    public int drain(int amount) {
        int removed = Math.max(0, Math.min(amount, energy));
        energy -= removed;
        if (removed > 0) onChanged.run();
        return removed;
    }

    @Override
    protected void onEnergyChanged(int previousAmount) {
        onChanged.run();
    }
}
