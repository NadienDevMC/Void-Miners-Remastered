package nadiendev.voidminersremastered.expansion.energy.common;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * {@link ItemAccess} over one slot of a legacy {@link IItemHandlerModifiable} (the Curios slots), so item energy
 * capabilities can write their changes back into the slot. Only the operations item capabilities need
 * (swap the stack for a modified one) are supported.
 */
@SuppressWarnings("removal") // Curios still hands out the legacy IItemHandler
public final class SlotItemAccess implements ItemAccess {
    private final IItemHandlerModifiable handler;
    private final int slot;

    private final SnapshotJournal<ItemStack> journal = new SnapshotJournal<>() {
        @Override
        protected ItemStack createSnapshot() {
            return handler.getStackInSlot(slot).copy();
        }

        @Override
        protected void revertToSnapshot(ItemStack snapshot) {
            handler.setStackInSlot(slot, snapshot);
        }
    };

    public SlotItemAccess(IItemHandlerModifiable handler, int slot) {
        this.handler = handler;
        this.slot = slot;
    }

    @Override
    public ItemResource getResource() {
        return ItemResource.of(handler.getStackInSlot(slot));
    }

    @Override
    public int getAmount() {
        return handler.getStackInSlot(slot).getCount();
    }

    @Override
    public int insert(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemStack current = handler.getStackInSlot(slot);
        int limit = Math.min(handler.getSlotLimit(slot), resource.getMaxStackSize());
        int inserted;
        if (current.isEmpty()) {
            inserted = Math.min(amount, limit);
        } else if (resource.matches(current)) {
            inserted = Math.min(amount, limit - current.getCount());
        } else {
            return 0;
        }
        if (inserted <= 0) return 0;
        journal.updateSnapshots(transaction);
        handler.setStackInSlot(slot, resource.toStack(current.getCount() + inserted));
        return inserted;
    }

    @Override
    public int extract(ItemResource resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        ItemStack current = handler.getStackInSlot(slot);
        if (current.isEmpty() || !resource.matches(current)) return 0;
        int extracted = Math.min(amount, current.getCount());
        if (extracted <= 0) return 0;
        journal.updateSnapshots(transaction);
        ItemStack left = current.copy();
        left.shrink(extracted);
        handler.setStackInSlot(slot, left);
        return extracted;
    }
}
