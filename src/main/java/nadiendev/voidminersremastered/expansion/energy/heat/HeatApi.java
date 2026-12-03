package nadiendev.voidminersremastered.expansion.energy.heat;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;

import java.util.List;

/**
 * Shared overheating contract used by every multiblock controller (Void Miner, Solar Panel and the new machines).
 * Controllers keep their own {@code float heat} (0..100) in NBT and call these pure functions.
 * The signatures are FIXED (other modules already call them); only the bodies may change.
 * <p>
 * Cooling blocks are NOT ModifierBlocks: they sit in modifier slots (they are in the
 * miner_modifiers / solar_modifiers block tags) and are counted with {@link #coolingPower(List)}.
 * <p>
 * All numbers come from {@code config/voidminers-energy.json5} (heatGainPerTick, machineHeatMultiplier,
 * passiveCoolingPerTick, idleCoolingPerTick, coolingPerPowerPerTick, penaltyStartHeat, minEfficiency, coolingPower).
 * Feature key {@code "cooling"} turns the whole heat system off (heat stays 0, no penalty).
 */
public final class HeatApi {
    public static final String FEATURE = "cooling";
    public static final float MAX_HEAT = 100f;

    private HeatApi() {}

    public static boolean isEnabled() {
        return FeatureConfig.isEnabled(FEATURE);
    }

    /** Total cooling power of the cooling blocks found in a matched structure. */
    public static int coolingPower(List<BlockInWorld> structureBlocks) {
        if (structureBlocks == null || !isEnabled()) return 0;
        int power = 0;
        for (BlockInWorld block : structureBlocks) {
            Block type = block.getState().getBlock();
            if (type instanceof CoolingBlock cooling) {
                power += cooling.power();
            }
        }
        return power;
    }

    /**
     * Next heat value (0..100) after one tick.
     *
     * @param machine e.g. "void_miner", "solar_panel", or a new machine id
     * @param tier    crystal tier name, e.g. "rubetine"
     * @param working true if the machine produced/consumed this tick
     */
    public static float updateHeat(float heat, String machine, String tier, boolean working, int coolingPower) {
        if (!isEnabled()) return 0f;
        EnergyConfig config = EnergyConfig.get();

        double next = heat;
        if (working) {
            Double gain = config.heatGainPerTick.get(tier);
            Double multiplier = config.machineHeatMultiplier.get(machine);
            next += (gain == null ? 0.0 : gain) * (multiplier == null ? 1.0 : multiplier);
        } else {
            next -= config.idleCoolingPerTick;
        }
        next -= config.passiveCoolingPerTick;
        next -= Math.max(0, coolingPower) * config.coolingPerPowerPerTick;

        if (next < 0) next = 0;
        if (next > MAX_HEAT) next = MAX_HEAT;
        return (float) next;
    }

    /** Output multiplier (0..1) for the given heat. 1 = no penalty. */
    public static float efficiency(float heat, String machine) {
        if (!isEnabled()) return 1f;
        EnergyConfig config = EnergyConfig.get();
        double start = Math.max(0, Math.min(config.penaltyStartHeat, MAX_HEAT - 0.001));
        if (heat <= start) return 1f;
        double min = Math.max(0, Math.min(1, config.minEfficiency));
        double progress = Math.min(1.0, (heat - start) / (MAX_HEAT - start));
        return (float) (1.0 - progress * (1.0 - min));
    }

    /** Adds heat lines to a controller's interaction tooltip (no-op when cooling is disabled). */
    public static void appendTooltip(float heat, int coolingPower, List<Component> tooltip) {
        if (!isEnabled()) return;

        ChatFormatting color = heat < 25 ? ChatFormatting.AQUA
                : heat < EnergyConfig.get().penaltyStartHeat ? ChatFormatting.YELLOW
                : heat < 85 ? ChatFormatting.GOLD
                : ChatFormatting.RED;

        tooltip.add(Component.translatable("tooltip.voidminersremastered.heat")
                .withStyle(ChatFormatting.RED)
                .append(Component.literal(String.format("%s §f%.1f%%", heatBar(heat), heat)).withStyle(color)));

        tooltip.add(Component.translatable("tooltip.voidminersremastered.heat.cooling")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(String.valueOf(coolingPower)).withStyle(ChatFormatting.WHITE)));

        float efficiency = efficiency(heat, "");
        if (efficiency < 1f) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.heat.penalty",
                    String.format("%.0f%%", efficiency * 100)).withStyle(ChatFormatting.RED));
        }
    }

    private static String heatBar(float heat) {
        int bars = (int) Math.min(16, heat / MAX_HEAT * 16);
        StringBuilder bar = new StringBuilder("§c");
        for (int i = 0; i < 16; i++) {
            if (i == bars) bar.append("§8");
            bar.append("▌");
        }
        return bar.append("§r").toString();
    }
}
