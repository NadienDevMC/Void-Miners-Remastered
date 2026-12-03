package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** FE-powered nanite equipment. Energy and installed modules live in data components of the stack. */
public interface NaniteGear {
    /** Capacity without modules. */
    int baseCapacity();

    /** Feature key of this item (e.g. "nanobot_gear.armor"). */
    String featureKey();

    /** True if area modules can be installed in this item. */
    default boolean acceptsAreaModules() {
        return false;
    }

    static int capacity(ItemStack stack) {
        if (!(stack.getItem() instanceof NaniteGear gear)) return 0;
        long total = gear.baseCapacity() + (long) capacityModules(stack) * NanobotConfig.get().CAPACITY_MODULE_BONUS;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, total));
    }

    static int energy(ItemStack stack) {
        return Math.min(stack.getOrDefault(NanobotContent.ENERGY.get(), 0), capacity(stack));
    }

    static void setEnergy(ItemStack stack, int energy) {
        stack.set(NanobotContent.ENERGY.get(), Math.max(0, Math.min(capacity(stack), energy)));
    }

    /** Removes the energy if all of it is available. */
    static boolean consume(ItemStack stack, int amount) {
        if (amount <= 0) return true;
        int energy = energy(stack);
        if (energy < amount) return false;
        setEnergy(stack, energy - amount);
        return true;
    }

    /** Adds up to {@code amount} and returns what was accepted. */
    static int charge(ItemStack stack, int amount) {
        int energy = energy(stack);
        int accepted = Math.max(0, Math.min(amount, capacity(stack) - energy));
        if (accepted > 0) setEnergy(stack, energy + accepted);
        return accepted;
    }

    static int capacityModules(ItemStack stack) {
        return stack.getOrDefault(NanobotContent.CAPACITY_MODULES.get(), 0);
    }

    static int areaModules(ItemStack stack) {
        return stack.getOrDefault(NanobotContent.AREA_MODULES.get(), 0);
    }

    static int barWidth(ItemStack stack) {
        int capacity = capacity(stack);
        return capacity <= 0 ? 0 : Math.round(13f * energy(stack) / capacity);
    }

    int BAR_COLOR = 0x3FD2FF;

    static void appendEnergyTooltip(ItemStack stack, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_gear.energy",
                String.format("%,d", energy(stack)), String.format("%,d", capacity(stack))).withStyle(ChatFormatting.GOLD));
        int capacityModules = capacityModules(stack);
        if (capacityModules > 0) {
            tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_gear.capacity_modules",
                    capacityModules, NanobotConfig.get().MAX_CAPACITY_MODULES).withStyle(ChatFormatting.AQUA));
        }
        tooltip.accept(Component.translatable("tooltip.voidminersremastered.nanite_gear.wireless").withStyle(ChatFormatting.DARK_AQUA));
    }
}
