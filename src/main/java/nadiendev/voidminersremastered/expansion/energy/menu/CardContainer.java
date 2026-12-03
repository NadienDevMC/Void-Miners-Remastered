package nadiendev.voidminersremastered.expansion.energy.menu;

import nadiendev.voidminersremastered.expansion.energy.item.WirelessCardItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * The two card slots of the Void Battery (slot 0: Infinite Range Card, slot 1: Dimensional Card), one item each.
 * Used by the block entity (server) and by the client side of the menu (no block entity).
 */
public class CardContainer extends SimpleContainer {
    public static final int SIZE = 2;

    private final Runnable onChanged;
    private boolean silent = false;

    public CardContainer(Runnable onChanged) {
        super(SIZE);
        this.onChanged = onChanged;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof WirelessCardItem card
                && card.getType() == (slot == 0 ? WirelessCardItem.Type.INFINITE_RANGE : WirelessCardItem.Type.DIMENSIONAL);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!silent && onChanged != null) onChanged.run();
    }

    /** Replaces a slot without triggering the change callback (used while loading from disk). */
    public void setSilently(int slot, ItemStack stack) {
        silent = true;
        try {
            setItem(slot, stack);
        } finally {
            silent = false;
        }
    }
}
