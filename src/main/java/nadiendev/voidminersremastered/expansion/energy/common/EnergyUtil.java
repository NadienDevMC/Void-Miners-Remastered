package nadiendev.voidminersremastered.expansion.energy.common;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.init.ModRarities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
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

    /** Gets an energy receiver at pos (tries the given side, then null, then every side). */
    @Nullable
    public static IEnergyStorage findReceiver(Level level, BlockPos pos, @Nullable Direction side) {
        IEnergyStorage storage = side != null ? level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side) : null;
        if (storage != null && storage.canReceive()) return storage;
        storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (storage != null && storage.canReceive()) return storage;
        for (Direction direction : Direction.values()) {
            storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction);
            if (storage != null && storage.canReceive()) return storage;
        }
        return null;
    }

    /** Sends up to max FE from the buffer into the receiver. Returns what was sent. */
    public static long send(LongEnergyBuffer from, IEnergyStorage to, long max) {
        long sent = 0;
        long budget = Math.min(max, from.getLongEnergy());
        while (budget > 0) {
            int offer = (int) Math.min(budget, Integer.MAX_VALUE);
            int accepted = to.receiveEnergy(offer, false);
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
    public static IEnergyStorage neighborReceiver(Level level, BlockPos from, Direction direction) {
        BlockPos target = from.relative(direction);
        if (!level.isLoaded(target) || level.getBlockEntity(target) == null) return null;
        IEnergyStorage receiver = level.getCapability(Capabilities.EnergyStorage.BLOCK, target, direction.getOpposite());
        return receiver != null && receiver.canReceive() ? receiver : null;
    }

    /** Pushes energy from a block's buffer to a neighbour on the given side. */
    public static long pushTo(Level level, BlockPos from, Direction direction, LongEnergyBuffer buffer, long max) {
        BlockPos target = from.relative(direction);
        if (!level.isLoaded(target) || level.getBlockEntity(target) == null) return 0;
        IEnergyStorage receiver = level.getCapability(Capabilities.EnergyStorage.BLOCK, target, direction.getOpposite());
        if (receiver == null || !receiver.canReceive()) return 0;
        return send(buffer, receiver, max);
    }

    /** Charges every FE item of the player's inventory (main, armour, offhand). Returns the FE used. */
    public static long chargeInventory(Player player, LongEnergyBuffer buffer, long perItem) {
        long used = 0;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (buffer.getLongEnergy() <= 0) break;
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            IEnergyStorage item = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (item == null || !item.canReceive()) continue;
            used += send(buffer, item, perItem);
        }
        return used;
    }
}
