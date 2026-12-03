package nadiendev.voidminersremastered.expansion.energy.common;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.init.ModRarities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

public final class EnergyUtil {
    private EnergyUtil() {}

    public static final String[] TIER_NAMES_EN = {
            "Rubetine", "Aurantium", "Citrinetine", "Verdium", "Azurine",
            "Caerium", "Amethystine", "Rosarium", "Ultimate"
    };

    public static int tierIndex(String tier) {
        int index = VoidMinersRemastered.TIERS.indexOf(tier);
        return Math.max(index, 0);
    }

    public static String tierDisplayName(String tier) {
        return TIER_NAMES_EN[tierIndex(tier)];
    }

    public static Rarity rarity(String tier) {
        return switch (tier) {
            case "aurantium" -> ModRarities.AURANTIUM;
            case "citrinetine" -> ModRarities.CITRINETINE;
            case "verdium" -> ModRarities.VERDIUM;
            case "azurine" -> ModRarities.AZURINE;
            case "caerium" -> ModRarities.CAERIUM;
            case "amethystine" -> ModRarities.AMETHYSTINE;
            case "rosarium" -> ModRarities.ROSARIUM;
            case "ultimate" -> ModRarities.ULTIMATE;
            default -> ModRarities.RUBETINE;
        };
    }

    public static String format(long value) {
        if (value < 1000) return value + " FE";
        String[] units = {"FE", "kFE", "MFE", "GFE", "TFE", "PFE", "EFE"};
        double scaled = value;
        int unit = 0;
        while (scaled >= 1000.0 && unit < units.length - 1) {
            scaled /= 1000.0;
            unit++;
        }
        return String.format("%.2f %s", scaled, units[unit]);
    }

    public static String bar(long current, long max) {
        int bars = max <= 0 ? 0 : (int) Math.min(16, (current * 16.0) / max);
        StringBuilder bar = new StringBuilder("§a");
        for (int i = 0; i < 16; i++) {
            if (i == bars) bar.append("§8");
            bar.append("▌");
        }
        return bar.append("§r").toString();
    }

    /** Sends a chat/overlay message to a player (26.1.2 has no Player#displayClientMessage; only the server sends them). */
    public static void message(Player player, Component component, boolean overlay) {
        if (player instanceof ServerPlayer serverPlayer) serverPlayer.sendSystemMessage(component, overlay);
    }

    /** True when the handler accepts at least 1 FE right now (replaces the old IEnergyStorage#canReceive). */
    public static boolean canReceive(@Nullable EnergyHandler handler) {
        if (handler == null) return false;
        try (Transaction transaction = Transaction.openRoot()) {
            return handler.insert(1, transaction) > 0;
        }
    }

    /** Gets an energy receiver at pos (tries the given side, then null, then every side). */
    @Nullable
    public static EnergyHandler findReceiver(Level level, BlockPos pos, @Nullable Direction side) {
        EnergyHandler storage = side != null ? level.getCapability(Capabilities.Energy.BLOCK, pos, side) : null;
        if (canReceive(storage)) return storage;
        storage = level.getCapability(Capabilities.Energy.BLOCK, pos, null);
        if (canReceive(storage)) return storage;
        for (Direction direction : Direction.values()) {
            storage = level.getCapability(Capabilities.Energy.BLOCK, pos, direction);
            if (canReceive(storage)) return storage;
        }
        return null;
    }

    /** Sends up to max FE from the buffer into the receiver. Returns what was sent. */
    public static long send(LongEnergyBuffer from, EnergyHandler to, long max) {
        long sent = 0;
        long budget = Math.min(max, from.getLongEnergy());
        while (budget > 0) {
            int offer = (int) Math.min(budget, Integer.MAX_VALUE);
            int accepted;
            try (Transaction transaction = Transaction.openRoot()) {
                accepted = to.insert(offer, transaction);
                if (accepted > 0) transaction.commit();
            }
            if (accepted <= 0) break;
            from.removeEnergy(accepted);
            sent += accepted;
            budget -= accepted;
            if (accepted < offer) break;
        }
        return sent;
    }

    /** Energy receiver of the block next to {@code from} in {@code direction}, or null. */
    @Nullable
    public static EnergyHandler neighborReceiver(Level level, BlockPos from, Direction direction) {
        BlockPos target = from.relative(direction);
        if (!level.isLoaded(target) || level.getBlockEntity(target) == null) return null;
        EnergyHandler receiver = level.getCapability(Capabilities.Energy.BLOCK, target, direction.getOpposite());
        return canReceive(receiver) ? receiver : null;
    }

    /** Pushes energy from a block's buffer to a neighbour on the given side. */
    public static long pushTo(Level level, BlockPos from, Direction direction, LongEnergyBuffer buffer, long max) {
        BlockPos target = from.relative(direction);
        if (!level.isLoaded(target) || level.getBlockEntity(target) == null) return 0;
        EnergyHandler receiver = level.getCapability(Capabilities.Energy.BLOCK, target, direction.getOpposite());
        if (receiver == null) return 0;
        return send(buffer, receiver, max);
    }

    /** Energy handler of the item in a player inventory slot (0..40), or null when it is not an energy item. */
    @Nullable
    public static EnergyHandler itemEnergy(Player player, int slot) {
        if (player.getInventory().getItem(slot).isEmpty()) return null;
        return ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
    }

    /** Charges every FE item of the player's inventory (main, armour, offhand). Returns the FE used. */
    public static long chargeInventory(Player player, LongEnergyBuffer buffer, long perItem) {
        long used = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (buffer.getLongEnergy() <= 0) break;
            EnergyHandler item = itemEnergy(player, slot);
            if (!canReceive(item)) continue;
            used += send(buffer, item, perItem);
        }
        return used;
    }
}
