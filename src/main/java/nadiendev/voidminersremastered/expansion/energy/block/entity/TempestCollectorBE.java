package nadiendev.voidminersremastered.expansion.energy.block.entity;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.energy.EnergyConfig;
import nadiendev.voidminersremastered.expansion.energy.block.EnergyControllerBlock;
import nadiendev.voidminersremastered.expansion.energy.block.TempestModifierBlock;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.event.TempestStrikes;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyMultiblocks;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlockEntities;
import nadiendev.voidminersremastered.expansion.energy.registry.EnergyBlocks;
import org.jetbrains.annotations.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Lightning generator. Natural bolts that fall within its capture radius are pulled onto the Storm Spire,
 * and while thundering it also calls down its own strikes. Rainfall Condensers add FE while it rains,
 * Ion Siphons add a little FE in any weather.
 */
public class TempestCollectorBE extends EnergyGeneratorBE {
    private long rainfallFe = 0;
    private long ionFe = 0;
    private long strikes = 0;
    private long lastStrikeTime = Long.MIN_VALUE / 2;
    @Nullable
    private BlockPos tip = null;

    public TempestCollectorBE(BlockPos pos, BlockState state) {
        super(EnergyBlockEntities.TEMPEST_COLLECTOR.get(), pos, state);
    }

    /** The unrotated tower pattern has its controller facing north (the tower extends south, behind it). */
    private static final Direction BASE_FACING = Direction.NORTH;

    /**
     * The Structure Builder, the ghost guide and the missing-blocks list place the tower BEHIND the controller, following
     * its facing. Matching still accepts the tower in any of the four rotations, so towers built earlier keep working.
     */
    @Override
    public Rotation structureRotation() {
        BlockState state = getBlockState();
        Direction facing = state.hasProperty(EnergyControllerBlock.FACING) ? state.getValue(EnergyControllerBlock.FACING) : BASE_FACING;
        for (Rotation rotation : Rotation.values()) {
            if (rotation.rotate(BASE_FACING) == facing) return rotation;
        }
        return Rotation.NONE;
    }

    @Override
    protected long configCapacity() {
        return EnergyConfig.get().tempest(tier).capacity;
    }

    public EnergyConfig.TempestTier config() {
        return EnergyConfig.get().tempest(tier);
    }

    /** Position of the Storm Spire found in the matched structure (the tower is not centred on the controller). */
    public BlockPos tipPos() {
        return tip != null ? tip : worldPosition.above(EnergyMultiblocks.tempestSpireHeight(tierIndex()));
    }

    /** True when it can receive lightning right now. */
    public boolean canCapture() {
        return level != null && !level.isClientSide() && foundStructure && FeatureConfig.isEnabled(featureKey());
    }

    /** Called when a bolt hits the Storm Spire (natural or own). */
    public void onStrike() {
        long gain = (long) (config().energyPerStrike * HeatApi.efficiency(heat, kind.id));
        energy.addEnergy(gain);
        strikes++;
        if (level != null) lastStrikeTime = level.getGameTime();
        heat = HeatApi.updateHeat(heat, kind.id, tier, true, coolingPower);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) TempestStrikes.register(level, worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) TempestStrikes.unregister(level, worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide()) TempestStrikes.unregister(level, worldPosition);
        super.onChunkUnloaded();
    }

    @Override
    protected void onStructureChecked() {
        tip = null;
        rainfallFe = 0;
        ionFe = 0;
        for (BlockInWorld block : matched) {
            if (block.getState().is(EnergyBlocks.STORM_SPIRE.get())) tip = block.getPos().immutable();
            if (block.getState().getBlock() instanceof TempestModifierBlock modifier && FeatureConfig.isEnabled(modifier.getFeatureKey())) {
                if (modifier.getType() == TempestModifierBlock.Type.RAINFALL) rainfallFe += modifier.fePerTick();
                else ionFe += modifier.fePerTick();
            }
        }
    }

    private boolean rainingHere() {
        return level != null && level.isRainingAt(tipPos().above());
    }

    @Override
    protected long baseGenerationPerTick() {
        return ionFe + (rainingHere() ? rainfallFe : 0);
    }

    @Override
    protected void work() {
        super.work();
        if (level == null) return;

        if (level.isThundering() && !energy.isFull()) {
            BlockPos tip = tipPos();
            if (level.getRandom().nextDouble() < config().strikeChancePerTick && level.canSeeSky(tip.above())) {
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.snapTo(Vec3.atBottomCenterOf(tip.above()));
                    bolt.setVisualOnly(EnergyConfig.get().tempestCapturedBoltsVisualOnly);
                    bolt.addTag(TempestStrikes.CAPTURED_TAG);
                    level.addFreshEntity(bolt);
                    onStrike();
                }
            }
            if (status == Status.WAITING) status = Status.WORKING;
        }
        if (status == Status.WAITING && level.getGameTime() - lastStrikeTime < 100) status = Status.WORKING;
    }

    @Override
    protected void addGeneratorDetails(List<Component> tooltip) {
        EnergyConfig.TempestTier config = config();
        String weather = level == null ? "clear" : level.isThundering() ? "thunder" : level.isRaining() ? "rain" : "clear";
        tooltip.add(Component.translatable("tooltip.voidminersremastered.energy.weather." + weather).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.energy.per_strike", EnergyUtil.format(config.energyPerStrike)).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.energy.strikes", strikes).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.voidminersremastered.energy.capture_radius", config.captureRadius).withStyle(ChatFormatting.GRAY));
        if (rainfallFe > 0 || ionFe > 0) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.energy.passive",
                    EnergyUtil.format(rainfallFe), EnergyUtil.format(ionFe)).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    protected void saveExtra(ValueOutput data) {
        super.saveExtra(data);
        data.putLong("strikes", strikes);
        if (tip != null) data.putLong("tip", tip.asLong());
    }

    @Override
    protected void loadExtra(ValueInput data) {
        super.loadExtra(data);
        strikes = data.getLongOr("strikes", 0L);
        tip = data.getLong("tip").map(BlockPos::of).orElse(null);
    }
}
