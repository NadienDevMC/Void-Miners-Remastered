package nadiendev.voidminersremastered.expansion.energy.menu;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.block.entity.VoidReservoirBE;
import nadiendev.voidminersremastered.expansion.energy.item.WirelessCardItem;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Menu of the Void Battery GUI: two card slots + the player inventory (both only active on the Wireless tab).
 * Values travel as ContainerData; every long is split in four 16-bit chunks because data slots are synced as shorts.
 * Buttons: 0..5 cycle the mode of the face with that Direction ordinal, 6 closes every face, 7 sets every face to
 * input, 8 sets every face to output, 9 toggles wireless charging for the player who clicked.
 */
public class VoidBatteryMenu extends AbstractContainerMenu {
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 4;
    public static final int DATA_TRANSFER = 8;
    public static final int DATA_FLOW = 12;
    public static final int DATA_FOUND = 16;
    public static final int DATA_MISSING = 17;
    public static final int DATA_HEAT = 18;
    public static final int DATA_COOLING = 19;
    public static final int DATA_STATUS = 20;
    public static final int DATA_TIER = 21;
    public static final int DATA_FACES = 22;
    public static final int DATA_SUBSCRIBED = 28;
    public static final int DATA_SUBS_COUNT = 29;
    public static final int DATA_CHUNKLOAD = 30;
    public static final int DATA_WIRELESS_OUT = 31;
    public static final int DATA_RANGE = 35;
    public static final int DATA_WIRELESS_ENABLED = 36;
    public static final int DATA_CARDS_CHUNKLOAD_CFG = 37;
    public static final int DATA_FACING = 38;
    public static final int DATA_COUNT = 39;

    public static final int BUTTON_ALL_CLOSED = 6;
    public static final int BUTTON_ALL_INPUT = 7;
    public static final int BUTTON_ALL_OUTPUT = 8;
    public static final int BUTTON_TOGGLE_WIRELESS = 9;

    /** Slot layout (GUI coordinates, relative to the panel). Shared with the screen. */
    public static final int[] CARD_SLOT_X = {182, 224};
    public static final int CARD_SLOT_Y = 51;
    public static final int INV_X = 48;
    public static final int INV_Y = 107;
    public static final int HOTBAR_Y = 165;

    private static final int CARD_SLOTS = 2;

    @Nullable
    private final VoidReservoirBE battery;
    private final ContainerData data;
    private final BlockPos pos;
    /** Client UI state: slots are only active while the Wireless tab is shown. */
    public boolean wirelessTab = false;

    /** Client side (created from the open-screen packet). */
    public VoidBatteryMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), null, new SimpleContainerData(DATA_COUNT), clientCards());
    }

    /** Server side. */
    public VoidBatteryMenu(int id, Inventory inventory, VoidReservoirBE battery) {
        this(id, inventory, battery.getBlockPos(), battery, perPlayerData(battery, inventory.player.getUUID()), battery.getCards());
    }

    private VoidBatteryMenu(int id, Inventory inventory, BlockPos pos, @Nullable VoidReservoirBE battery, ContainerData data, IItemHandler cards) {
        super(EnergyMenus.VOID_BATTERY.get(), id);
        this.pos = pos;
        this.battery = battery;
        this.data = data;

        for (int i = 0; i < CARD_SLOTS; i++) {
            addSlot(new CardSlot(cards, i, CARD_SLOT_X[i], CARD_SLOT_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new InvSlot(inventory, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new InvSlot(inventory, col, INV_X + col * 18, HOTBAR_Y));
        }
        addDataSlots(data);
    }

    private static ItemStackHandler clientCards() {
        return new ItemStackHandler(CARD_SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getItem() instanceof WirelessCardItem card
                        && card.getType() == (slot == 0 ? WirelessCardItem.Type.INFINITE_RANGE : WirelessCardItem.Type.DIMENSIONAL);
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }
        };
    }

    /** The battery data plus the opt-in flag of this specific viewer. */
    private static ContainerData perPlayerData(VoidReservoirBE battery, UUID viewer) {
        ContainerData base = battery.menuData();
        return new ContainerData() {
            @Override
            public int get(int index) {
                return index == DATA_SUBSCRIBED ? (battery.isSubscribed(viewer) ? 1 : 0) : base.get(index);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    private class CardSlot extends SlotItemHandler {
        CardSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isActive() {
            return wirelessTab;
        }
    }

    private class InvSlot extends Slot {
        InvSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return wirelessTab;
        }
    }

    public BlockPos getPos() {
        return pos;
    }

    private long readLong(int base) {
        long value = 0;
        for (int part = 0; part < 4; part++) {
            value |= ((long) (data.get(base + part) & 0xFFFF)) << (16 * part);
        }
        return value;
    }

    public long energy() {
        return readLong(DATA_ENERGY);
    }

    public long capacity() {
        return readLong(DATA_CAPACITY);
    }

    public long transferLimit() {
        return readLong(DATA_TRANSFER);
    }

    /** Net FE per tick (negative while discharging). */
    public long netFlow() {
        return readLong(DATA_FLOW);
    }

    /** FE per tick currently sent to players (wireless). */
    public long wirelessOutput() {
        return readLong(DATA_WIRELESS_OUT);
    }

    public boolean structureComplete() {
        return data.get(DATA_FOUND) != 0;
    }

    public int missingBlocks() {
        return data.get(DATA_MISSING) & 0xFFFF;
    }

    public float heat() {
        return data.get(DATA_HEAT) / 10f;
    }

    public int coolingPower() {
        return data.get(DATA_COOLING) & 0xFFFF;
    }

    public int tierIndex() {
        return data.get(DATA_TIER) & 0xFFFF;
    }

    /** Mode ordinal (VoidReservoirBE.FaceMode) of a face. */
    public int faceMode(Direction face) {
        return data.get(DATA_FACES + face.ordinal()) & 0xFFFF;
    }

    /** Outward direction of the controller (the face it sits in). */
    public Direction facing() {
        return Direction.from2DDataValue(data.get(DATA_FACING) & 3);
    }

    public boolean subscribed() {
        return data.get(DATA_SUBSCRIBED) != 0;
    }

    public int subscriberCount() {
        return data.get(DATA_SUBS_COUNT) & 0xFFFF;
    }

    public boolean chunkLoading() {
        return data.get(DATA_CHUNKLOAD) != 0;
    }

    public int baseRangeChunks() {
        return data.get(DATA_RANGE) & 0xFFFF;
    }

    public boolean wirelessEnabled() {
        return data.get(DATA_WIRELESS_ENABLED) != 0;
    }

    public boolean cardsChunkLoadConfigured() {
        return data.get(DATA_CARDS_CHUNKLOAD_CFG) != 0;
    }

    public boolean hasInfiniteCard() {
        return slots.get(0).hasItem();
    }

    public boolean hasDimensionalCard() {
        return slots.get(1).hasItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (battery == null || battery.isRemoved()) return false;
        if (id >= 0 && id < 6) {
            battery.cycleFace(Direction.values()[id]);
        } else if (id == BUTTON_ALL_CLOSED) {
            battery.setAllFaces(VoidReservoirBE.FaceMode.NONE);
        } else if (id == BUTTON_ALL_INPUT) {
            battery.setAllFaces(VoidReservoirBE.FaceMode.INPUT);
        } else if (id == BUTTON_ALL_OUTPUT) {
            battery.setAllFaces(VoidReservoirBE.FaceMode.OUTPUT);
        } else if (id == BUTTON_TOGGLE_WIRELESS) {
            if (!FeatureConfig.isEnabled(VoidReservoirBE.WIRELESS_FEATURE)) return false;
            battery.toggleSubscriber(player.getUUID());
        } else {
            return false;
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < CARD_SLOTS) {
            if (!moveItemStackTo(stack, CARD_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, CARD_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return battery == null || (!battery.isRemoved() && Container.stillValidBlockEntity(battery, player));
    }
}
