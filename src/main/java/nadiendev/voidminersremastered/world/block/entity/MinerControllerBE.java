package nadiendev.voidminersremastered.world.block.entity;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.config.MinerConfigLoader;
import nadiendev.voidminersremastered.expansion.energy.heat.HeatApi;
import nadiendev.voidminersremastered.expansion.mining.MinerKind;
import nadiendev.voidminersremastered.expansion.mining.augment.MinerAugments;
import nadiendev.voidminersremastered.expansion.mining.augment.ResonatorItem;
import nadiendev.voidminersremastered.expansion.mining.laser.KindModifierBlock;
import nadiendev.voidminersremastered.world.block.MinerControllerBlock;
import nadiendev.voidminersremastered.init.CrystalSet;
import nadiendev.voidminersremastered.init.ModDataComponents;
import nadiendev.voidminersremastered.init.ModRarities;
import nadiendev.voidminersremastered.world.block.ModifierBlock;
import nadiendev.voidminersremastered.common.energy.MinerEnergyStorage;
import nadiendev.voidminersremastered.init.ModBlockEntities;
import nadiendev.voidminersremastered.init.ModItems;
import nadiendev.voidminersremastered.server.recipe.MinerRecipe;
import nadiendev.voidminersremastered.server.recipe.WeightedStack;
import nadiendev.voidminersremastered.util.ListUtil;
import nadiendev.voidminersremastered.util.MiscUtil;
import nadiendev.voidminersremastered.world.multiblock.MinerMultiblocks;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockMatchResult;
import nadiendev.voidminersremastered.world.multiblock.MultiBlockPattern;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class MinerControllerBE extends BlockEntity implements StructureDeconstructable {

    public static final int ENERGY_CAPACITY = Integer.MAX_VALUE;
    private static final int BASE_OUTPUT_SLOTS = 9;
    private Item upgradeItem = Items.AIR;

    private MinerEnergyStorage energyHandler = createEnergyStorage(ENERGY_CAPACITY, ENERGY_CAPACITY, 0, 0);
    private ItemStacksResourceHandler itemHandler = createItemHandler(BASE_OUTPUT_SLOTS);

    public boolean foundStructure = false;
    private int progress = 0;

    public boolean showStructure = false;

    private final Map<BlockInWorld, MinerConfigLoader.ModifierConfig> modifierMap = new HashMap<>();

    private Identifier structure;
    private String name;

    public boolean canSeeBedrockOrVoid = false;
    public boolean enoughPower = false;

    public boolean enoughPowerForNextOperation = false;

    private HaltReason haltReason = HaltReason.NONE;

    private boolean dimensionOK = false;

    private int checkStructureTTL = 0;

    @Nullable
    private Direction exportSide = null;
    private int exportCooldown = 0;

    // Overheating (HeatApi) and Void Resonator (mining expansion)
    private float heat = 0f;
    private int coolingPower = 0;
    private ItemStack resonator = ItemStack.EMPTY;
    private int resonatorCharges = 0;
    /** Kind modifiers found around a Void Resourceful Laser (union of their recipe kinds). */
    private EnumSet<MinerKind> activeKinds = EnumSet.noneOf(MinerKind.class);

    /**
     * Output inventory of the miner.
     *
     * <p>{@code ItemStackHandler} is deprecated in 26.1.2 and {@code Capabilities.Item.BLOCK} resolves to
     * {@code ResourceHandler<ItemResource>}, so the handler is now an {@link ItemStacksResourceHandler}.
     * {@link #serialize}/{@link #deserialize} are overridden to keep writing the exact NBT layout the
     * 1.21.1 {@code ItemStackHandler} produced ({@code {Items:[{Slot:i, id:.., count:.., components:{}}], Size:n}}),
     * so already-built miners keep their inventory when the world is upgraded.
     */
    public static class MinerItemHandler extends ItemStacksResourceHandler {
        public MinerItemHandler(int size) {
            super(size);
        }

        @Override
        @SuppressWarnings("deprecation") // ValueOutput#store(MapCodec, T) is the only way to merge a stack into a compound
        public void serialize(ValueOutput output) {
            ValueOutput.ValueOutputList items = output.childrenList("Items");
            for (int i = 0; i < size(); i++) {
                ItemStack stack = ItemUtil.getStack(this, i);
                if (!stack.isEmpty()) {
                    ValueOutput entry = items.addChild();
                    entry.putInt("Slot", i);
                    entry.store(ItemStack.MAP_CODEC, stack);
                }
            }
            output.putInt("Size", size());
        }

        @Override
        @SuppressWarnings("deprecation") // ValueInput#read(MapCodec) mirrors the write above
        public void deserialize(ValueInput input) {
            int storedSize = input.getIntOr("Size", size());
            if (storedSize <= 0) storedSize = size();

            NonNullList<ItemStack> loaded = NonNullList.withSize(storedSize, ItemStack.EMPTY);
            input.childrenList("Items").ifPresent(list -> {
                for (ValueInput entry : list) {
                    int slot = entry.getIntOr("Slot", -1);
                    if (slot >= 0 && slot < loaded.size()) {
                        entry.read(ItemStack.MAP_CODEC).ifPresent(stack -> loaded.set(slot, stack));
                    }
                }
            });
            setStacks(loaded);
        }
    }

    private MinerEnergyStorage createEnergyStorage(int capacity, int maxReceive, int maxExtract, int energy) {
        return new MinerEnergyStorage(capacity, maxReceive, maxExtract, energy) {
            @Override
            protected void onEnergyChanged(int previousAmount) {
                MinerControllerBE.this.setChanged();
            }
        };
    }

    private ItemStacksResourceHandler createItemHandler(int slots) {
        return new MinerItemHandler(slots) {
            @Override
            protected void onContentsChanged(int index, ItemStack previousContents) {
                MinerControllerBE.this.setChanged();
            }
        };
    }

    private void recalculateStorageFromUpgrades() {
        if(this.upgradeItem == Items.AIR) return;

        Integer extraSlots = this.upgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get());
        if (extraSlots == null) return;

        int desiredSlots = BASE_OUTPUT_SLOTS + extraSlots;
        if (desiredSlots != itemHandler.size()) {
            replaceItemHandler(desiredSlots);
        }
    }

    private void replaceItemHandler(int newSlots) {
        ItemStacksResourceHandler newHandler = createItemHandler(newSlots);

        // Copy existing stacks into new handler
        NonNullList<ItemStack> previous = itemHandler.copyToList();
        int copySlots = Math.min(previous.size(), newSlots);
        for (int i = 0; i < copySlots; i++) {
            ItemStack stack = previous.get(i);
            if (!stack.isEmpty()) {
                newHandler.set(i, ItemResource.of(stack), stack.getCount());
            }
        }

        this.itemHandler = newHandler;

        // The capability instance changed: tell the level so neighbours re-resolve it.
        invalidateCapabilities();
    }

    public MinerControllerBE(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.MINER_CONTROLLER_BASE_BE.get(), pPos, pBlockState);
    }

    /** For the other miner families (Void Resourceful Laser), which have their own block entity type. */
    protected MinerControllerBE(BlockEntityType<?> type, BlockPos pPos, BlockState pBlockState) {
        super(type, pPos, pBlockState);
    }

    public void setup(Identifier structure, String name) {
        this.structure = structure;
        this.name = name;
        setupEnergyStorage();
    }

    /** Miner family (recipe "kind"), taken from the controller block. */
    public MinerKind kind() {
        return getBlockState().getBlock() instanceof MinerControllerBlock block ? block.kind() : MinerKind.ORE;
    }

    /** On/off switch in voidminers-features.json5 ("void_miner.<tier>", "resourceful_laser.<tier>"). */
    public String featureKey() {
        return getBlockState().getBlock() instanceof MinerControllerBlock block ? block.featureKey() : MinerKind.ORE.featureKey(String.valueOf(name));
    }

    /** Energy / duration / consumption for this controller. */
    public MinerConfigLoader.Config controllerConfig() {
        if (getBlockState().getBlock() instanceof MinerControllerBlock block) {
            return block.controllerConfig();
        }
        return MinerConfigLoader.getInstance().getConfig(name);
    }

    public String getTierName() {
        return name;
    }

    public float getHeat() {
        return heat;
    }

    public int getCoolingPower() {
        return coolingPower;
    }

    public ItemStack getResonator() {
        return resonator;
    }

    public int getResonatorCharges() {
        return resonatorCharges;
    }

    /**
     * Loads resonator items. Only one resonator type at a time; returns how many items were used.
     */
    public int loadResonator(ItemStack stack) {
        if (!(stack.getItem() instanceof ResonatorItem item)) return 0;
        if (resonatorCharges > 0 && !resonator.isEmpty() && !resonator.is(stack.getItem())) return 0;
        int perItem = item.chargesPerItem();
        if (perItem <= 0) return 0;
        int maxCharges = perItem * 64;
        int room = (maxCharges - resonatorCharges) / perItem;
        int used = Math.min(room, stack.getCount());
        if (used <= 0) return 0;
        resonator = stack.copyWithCount(1);
        resonatorCharges += used * perItem;
        sync();
        return used;
    }

    public void setupEnergyStorage() {
        int storage = controllerConfig().energyStorage();

        if (!MinerConfigLoader.getInstance().ALLOW_NO_ENERGY_MINERS && storage <= 0) storage = ENERGY_CAPACITY;

        int currentEnergy = energyHandler != null ? energyHandler.getEnergyStored() : 0;

        if (energyHandler != null) {
            energyHandler.setCapacity(storage);
            if (currentEnergy > storage) {
                energyHandler.setEnergy(storage);
            }
        } else {
            energyHandler = createEnergyStorage(storage, Integer.MAX_VALUE, 0, currentEnergy);
        }
    }

    public int getBeamColor() {
        return MiscUtil.colorMap.getOrDefault(name, 0xFFFFFFFF);
    }

    public List<Component> getInteractionTooltip() {
        List<Component> tooltip = new ArrayList<>();
        int titleColor = Integer.parseInt(ModRarities.getColorForCrystal(name).getHexColor().substring(1), 16);
        MutableComponent title = kind() == MinerKind.ORE
                ? Component.literal(name.toUpperCase() + " MINER").withColor(titleColor)
                : Component.literal(name.toUpperCase() + " ").withColor(titleColor)
                        .append(Component.translatable("tooltip.voidminersremastered.mining.kind." + kind().id).withColor(titleColor));
        tooltip.add(Component.literal("═══ ").withStyle(ChatFormatting.GRAY)
                .append(title
                        .append(Component.literal(" ═══").withStyle(ChatFormatting.GRAY))));

        MutableComponent status = Component.translatable("tooltip.voidminersremastered.controller.status.status").withStyle(ChatFormatting.GOLD);

        if (foundStructure && isMissingKindModifier()) {
            status.append(Component.translatable("tooltip.voidminersremastered.mining.laser.no_kind").withStyle(ChatFormatting.RED));
            tooltip.add(status);
            tooltip.add(Component.translatable("tooltip.voidminersremastered.mining.laser.install_kind").withStyle(ChatFormatting.YELLOW));
            return tooltip;
        }

        switch (haltReason) {
            case NONE:
                if(enoughPowerForNextOperation) {
                    status.append(Component.translatable("tooltip.voidminersremastered.controller.status.working").withStyle(ChatFormatting.GREEN));
                    tooltip.add(status);
                } else {
                    status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_slow").withStyle(ChatFormatting.RED));
                    tooltip.add(status);
                    tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.status.not_enough_power_for_next_operation").withStyle(ChatFormatting.YELLOW));
                }

                addMinerInfo(tooltip);
                break;
            case NO_RECIPES_IN_DIMENSION:
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_impossible").withStyle(ChatFormatting.RED));
                tooltip.add(status);

                assert level != null;
                String dimName = Component.translatable("dimension." +  level.dimension().identifier().toLanguageKey()).getString();

                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.dimension_not_ok", dimName));
                break;
            case STRUCTURE_NOT_FOUND: {
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.structure_incomplete").withStyle(ChatFormatting.RED));
                tooltip.add(status);

                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.structure_not_found").withStyle(ChatFormatting.YELLOW));

                MiscUtil.getNeededBlocks(MiscUtil.structureMap.get(structure.toString())).forEach((string, integer) -> {
                    tooltip.add(Component.literal("• ").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal(string.contains("Null") ? "Modifier" : string).withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(String.valueOf(integer)).withStyle(ChatFormatting.RED)));
                });
                break;
            }
            case TOO_MUCH_ITEM_MULTIPLIER:
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_stopped").withStyle(ChatFormatting.RED));
                tooltip.add(status);

                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.too_much_item_multiplier", itemHandler.size() * 64).withStyle(ChatFormatting.YELLOW));

                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.max_storage_upgrade_tip").withStyle(ChatFormatting.YELLOW));

                addMinerInfo(tooltip);
                break;
            case NOT_ENOUGH_EMPTY_SLOTS:
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_stopped").withStyle(ChatFormatting.RED));
                tooltip.add(status);
                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.not_enough_empty_slots").withStyle(ChatFormatting.YELLOW));

                addMinerInfo(tooltip);
                break;
            case NO_BEDROCK_OR_VOID_VIEW:
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_stopped").withStyle(ChatFormatting.RED));
                tooltip.add(status);
                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.halt_reason.no_bedrock_or_void_view").withStyle(ChatFormatting.YELLOW));

                addMinerInfo(tooltip);
                break;
            case NOT_ENOUGH_POWER:
                status.append(Component.translatable("tooltip.voidminersremastered.controller.status.mining_stopped").withStyle(ChatFormatting.RED));
                tooltip.add(status);
                tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.status.not_enough_power").withStyle(ChatFormatting.YELLOW));

                addMinerInfo(tooltip);
                break;
        }

        return tooltip;
    }

    private void addMinerInfo(List<Component> tooltip) {
        String energyBar = getEnergyBar(energyHandler.getEnergyStored(), energyHandler.getMaxEnergyStored());
        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.energy")
                .append(Component.literal(String.format(
                        "%s §f%,d §7/ §f%,d RF", energyBar, energyHandler.getEnergyStored(), energyHandler.getMaxEnergyStored()))));

        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.consumption")
                .append(Component.literal(String.format(
                        "§f%,d RF/tick §b(%.2f×)", getRFPerTick(), getEnergyModifierMultiplier()))));

        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.duration")
                .append(Component.literal(String.format(
                        "§f%d ticks §b(%.2f×)", getMaxProgress(), getSpeedModifierMultiplier()))));

        if (getItemModifierMultiplier() != 1.0f) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.item_boost")
                    .append(Component.literal(String.format(
                            "§f%d×", (int) getItemModifierMultiplier()))));
        }

        float progressPercent = getMaxProgress() == 0 ? 0F : (float) getProgress() / getMaxProgress();
        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.progress")
                .append(Component.literal(String.format(
                        "§r%s §f%.2f%%", getProgressBar(progressPercent), progressPercent * 100))));

        tooltip.add(getUpgradeInfoText());

        if (!resonator.isEmpty() && resonatorCharges > 0) {
            tooltip.add(Component.translatable("tooltip.voidminersremastered.mining.controller.resonator").withStyle(ChatFormatting.AQUA)
                    .append(Component.translatable(resonator.getItem().getDescriptionId()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + resonatorCharges + ")").withStyle(ChatFormatting.GRAY)));
        }

        HeatApi.appendTooltip(heat, coolingPower, tooltip);

        tooltip.add(Component.translatable("tooltip.voidminersremastered.controller.export").withStyle(ChatFormatting.AQUA)
                .append(exportSide == null
                        ? Component.translatable("tooltip.voidminersremastered.controller.export.none").withStyle(ChatFormatting.WHITE)
                        : Component.translatable("tooltip.voidminersremastered.controller.export.side." + exportSide.getName()).withStyle(ChatFormatting.WHITE)));
    }

    private String getEnergyBar(int current, int max) {
        float percent = (float) current / max;
        int bars = (int) (percent * 16);
        StringBuilder bar = new StringBuilder("§a");

        for (int i = 0; i < 16; i++) {
            if (i < bars) {
                bar.append("▌");
            } else if (i == bars && (long) current + getRFPerTick() + 1 > max) {
                bar.append("▌");
            } else {
                bar.append("§8▌");
            }
        }
        return bar + "§r";
    }

    private String getProgressBar(float percent) {
        int bars = (int) (percent * 16);
        StringBuilder bar = new StringBuilder("§e");

        for (int i = 0; i < 16; i++) {
            if (i < bars) {
                bar.append("▌");
            } else if (i == bars && percent * 16 - bars > 0.5) {
                bar.append("▌");
            } else {
                bar.append("§8▌");
            }
        }
        return bar + "§r";
    }

    private Component getUpgradeInfoText() {
        if(this.upgradeItem == Items.AIR) {
            return Component.literal("⚙ UPGRADE: ").withStyle(ChatFormatting.AQUA)
                    .append(Component.literal("No upgrades applied.").withStyle(ChatFormatting.WHITE));
        }

        return Component.literal("⚙ UPGRADE: ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable(this.upgradeItem.getDescriptionId()).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" (+" + this.upgradeItem.components().get(ModDataComponents.MAX_STORAGE_UPGRADE_SLOTS.get()) + " slots)").withStyle(ChatFormatting.GRAY));
    }

    public void updateShowStructure() {
        showStructure = !showStructure;
        sync();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);

        ValueOutput data = output.child(VoidMinersRemastered.MODID);
        // 1.21.1 wrote EnergyStorage#serializeNBT, which was a bare IntTag under "energy" -> same NBT.
        if (energyHandler != null) data.putInt("energy", energyHandler.getEnergyStored());
        itemHandler.serialize(data.child("items"));
        data.putString("upgradeItem", this.upgradeItem.toString());
        data.putInt("progress", this.progress);
        if (name != null) data.putString("name", this.name);
        if (structure != null) data.putString("structure", structure.toString());
        data.putBoolean("showStructure", showStructure);
        data.putBoolean("canSeeBedrockOrVoid", canSeeBedrockOrVoid);
        data.putBoolean("foundStructure", foundStructure);
        data.putBoolean("enoughPower", enoughPower);
        if (exportSide != null) data.putString("exportSide", exportSide.getName());
        data.putFloat("heat", heat);
        data.putString("kinds", String.join(",", activeKinds.stream().map(k -> k.id).toList()));
        data.putInt("coolingPower", coolingPower);
        if (!resonator.isEmpty()) data.store("resonator", ItemStack.OPTIONAL_CODEC, resonator);
        data.putInt("resonatorCharges", resonatorCharges);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);

        Optional<ValueInput> maybeData = input.child(VoidMinersRemastered.MODID);
        if (maybeData.isEmpty())
            return;

        ValueInput data = maybeData.get();

        data.getInt("energy").ifPresent(stored -> energyHandler.setEnergy(stored));

        data.child("items").ifPresent(itemHandler::deserialize);

        data.getString("upgradeItem").ifPresent(raw -> {
            Identifier itemId = Identifier.tryParse(raw);
            if (itemId != null && itemId.getNamespace().equals(VoidMinersRemastered.MODID)
                    && ModItems.RENAMED_ITEMS.containsKey(itemId.getPath())) {
                this.upgradeItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(
                        VoidMinersRemastered.MODID, ModItems.RENAMED_ITEMS.get(itemId.getPath())));
                return;
            }
            Item item = itemId != null ? BuiltInRegistries.ITEM.getValue(itemId) : null;
            this.upgradeItem = item != null ? item : Items.AIR;
        });

        this.progress = data.getIntOr("progress", this.progress);

        data.getString("name").ifPresent(loaded -> this.name = loaded);

        data.getString("structure").ifPresent(loaded -> this.structure = Identifier.parse(loaded));

        this.showStructure = data.getBooleanOr("showStructure", this.showStructure);
        this.canSeeBedrockOrVoid = data.getBooleanOr("canSeeBedrockOrVoid", this.canSeeBedrockOrVoid);
        this.foundStructure = data.getBooleanOr("foundStructure", this.foundStructure);
        // NOTE: key mismatch preserved from 1.21.1 -- saved as "enoughPower", read back as "enoughRF".
        this.enoughPower = data.getBooleanOr("enoughRF", this.enoughPower);

        this.exportSide = data.getString("exportSide").map(Direction::byName).orElse(null);

        heat = data.getFloatOr("heat", 0f);
        activeKinds = EnumSet.noneOf(MinerKind.class);
        for (String id : data.getStringOr("kinds", "").split(",")) {
            if (!id.isEmpty()) activeKinds.add(MinerKind.byId(id));
        }
        coolingPower = data.getIntOr("coolingPower", 0);
        resonator = data.read("resonator", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        resonatorCharges = data.getIntOr("resonatorCharges", 0);

        recalculateStorageFromUpgrades();

        sync();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        setupEnergyStorage();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider pRegistries) {
        // getUpdateTag still returns a CompoundTag, while saveAdditional now takes a ValueOutput.
        // saveCustomOnly(Provider) is the vanilla bridge (BlockEntity.java:160-169): it builds a
        // TagValueOutput, runs saveAdditional on it and returns the resulting tag.
        return saveCustomOnly(pRegistries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // handleUpdateTag(ValueInput) is no longer overridden: the NeoForge default
    // (IBlockEntityExtension.java:47) already routes to loadWithComponents -> loadAdditional.

    public MinerEnergyStorage getEnergyStorage() {
        return energyHandler;
    }

    public ItemStacksResourceHandler getItemHandler() {
        return itemHandler;
    }

    public int getProgress() {
        return progress;
    }

    private long lastProcessedGameTime = Long.MIN_VALUE;

    private boolean workedThisTick = false;
    private long lastHeatGameTime = Long.MIN_VALUE;

    public void tick(Level pLevel, BlockPos pPos, BlockState pState, Identifier structure, String name) {
        if (level == null || level.isClientSide()) return;

        // Disabled in voidminers-features.json5: the miner stays in the world but does nothing.
        if (!FeatureConfig.isEnabled(featureKey())) return;

        long gameTime = level.getGameTime();
        if (lastHeatGameTime != gameTime) {
            // once per game tick: heat goes up while it mined last tick, down otherwise
            heat = HeatApi.updateHeat(heat, kind().heatId, name == null ? "" : name, workedThisTick, coolingPower);
            workedThisTick = false;
            lastHeatGameTime = gameTime;
        }

        tickMiner(pLevel, pPos, pState, structure, name);
    }

    private void tickMiner(Level pLevel, BlockPos pPos, BlockState pState, Identifier structure, String name) {
        long gameTime = level.getGameTime();

        if (!MinerConfigLoader.getInstance().ALLOW_TICK_ACCELERATION) {
            if (this.lastProcessedGameTime == gameTime) return;
            this.lastProcessedGameTime = gameTime;
        }

        // only check dimension once (a laser without kind modifiers has no recipes yet: wait for them)
        if (isMissingKindModifier()) {
            dimensionOK = false;
        } else if(!dimensionOK && haltReason != HaltReason.NO_RECIPES_IN_DIMENSION) {
            if (allRecipes().isEmpty()) {
                haltReason = HaltReason.NO_RECIPES_IN_DIMENSION;
                return;
            }
            dimensionOK = true;
        } else if (haltReason == HaltReason.NO_RECIPES_IN_DIMENSION) {
            return;
        }

        if(getStructure() == null) {
            setup(structure, name);
        }

        if (exportSide != null) {
            if (exportCooldown <= 0) {
                exportToSide();
                exportCooldown = Math.max(1, MinerConfigLoader.getInstance().EXPORT_INTERVAL_TICKS);
            } else {
                exportCooldown--;
            }
        }

        if(this.lastProcessedGameTime != gameTime) {
            if(checkStructureTTL == 0) {
                checkStructure(level, pPos);
                checkStructureTTL = 20; // only check structure every 20 ticks even if tick accelerated
                sync();
            }
            checkStructureTTL--;
        }

        if (!foundStructure) {
            haltReason = HaltReason.STRUCTURE_NOT_FOUND;
            return;
        }

        if (isMissingKindModifier()) {
            haltReason = HaltReason.NONE;
            return;
        }

        if (showStructure) {
            updateShowStructure();
        }

        canSeeBedrockOrVoid = hasViewOnBedrockOrVoid(pPos);
        sync();

        if(!canSeeBedrockOrVoid) {
            haltReason = HaltReason.NO_BEDROCK_OR_VOID_VIEW;
            return;
        }

        if(!MinerConfigLoader.getInstance().MINERS_AUTO_EXPORT_INSTEAD_OF_FILLING_THEIR_OWN_INVENTORY) {
            int itemModMultMultiplier = (int) getItemModifierMultiplier();

            if (!MinerConfigLoader.getInstance().MINERS_FILL_ALL_SLOTS) {
                if (itemModMultMultiplier > itemHandler.size() * 64) {
                    haltReason = HaltReason.TOO_MUCH_ITEM_MULTIPLIER;
                    return;
                }
                if(!hasEnoughEmptySlots(itemModMultMultiplier / 64)) {
                    haltReason = HaltReason.NOT_ENOUGH_EMPTY_SLOTS;
                    return;
                }
            }

            if(isItemHandlerFull()) {
                haltReason = HaltReason.NOT_ENOUGH_EMPTY_SLOTS;
                return;
            }
        }

        int rfPerTick = getRFPerTick();

        enoughPower = rfPerTick <= energyHandler.getEnergyStored();
        enoughPowerForNextOperation = rfPerTick * 2 <= energyHandler.getEnergyStored();
        sync();

        if (!enoughPower) {
            haltReason = HaltReason.NOT_ENOUGH_POWER;
            return;
        }

        haltReason = HaltReason.NONE;

        // Overheated (HeatApi): no work until it cools down.
        if (HeatApi.efficiency(heat, kind().heatId) <= 0f) {
            return;
        }

        progress++;
        workedThisTick = true;
        energyHandler.removeEnergy(rfPerTick);
        sync();

        if (progress < getMaxProgress()) {
            return;
        }

        List<WeightedStack> allOutputs = new ArrayList<>();

        for (MinerRecipe recipe : allRecipes()) {
            allOutputs.add(recipe.output().copy());
        }

        // Void Resonator: forces / favours its target and uses one charge.
        MinerAugments.ResonatorResult resonance = MinerAugments.applyResonator(allOutputs, resonator, resonatorCharges);
        if (resonance.consumed()) {
            resonatorCharges--;
            if (resonatorCharges <= 0) {
                resonatorCharges = 0;
                resonator = ItemStack.EMPTY;
            }
        }

        ItemStack rolled = resonance.forced() != null ? resonance.forced() : getWeightedItem(allOutputs, level.getRandom());
        ItemStack output = getBoostedStack(applyGemOutput(rolled));

        if(!MinerConfigLoader.getInstance().MINERS_AUTO_EXPORT_INSTEAD_OF_FILLING_THEIR_OWN_INVENTORY) {
            for (int i = 0; i < itemHandler.size(); i++) {
                if (output.isEmpty()) break;
                if (!isItemValid(output, ItemUtil.getStack(itemHandler, i))) continue;
                // Opens (and commits) its own root transaction; returns what did not fit.
                output = ItemUtil.insertItemReturnRemaining(itemHandler, i, output, false, null);
            }
        } else {
            pushItemsToNeighbors(output);
        }

        if (exportSide != null) {
            exportToSide();
        }

        progress = 0;
        sync();
    }

    private void pushItemsToNeighbors(ItemStack outputStack) {
        if (level == null || level.isClientSide()) return;
        if (outputStack.isEmpty()) return;

        int remainingCount = outputStack.getCount();
        ItemResource resource = ItemResource.of(outputStack);

        for (Direction dir : Direction.values()) {
            if (remainingCount <= 0) break;

            BlockPos neighborPos = worldPosition.relative(dir);
            BlockEntity neighbor = level.getBlockEntity(neighborPos);
            if (neighbor == null) continue;

            ResourceHandler<ItemResource> receiver = level.getCapability(
                    Capabilities.Item.BLOCK,
                    neighborPos,
                    dir.getOpposite()
            );

            if (receiver == null) continue;

            // insertStacking with a null transaction opens a root transaction and commits it,
            // which is the 26.1.2 equivalent of ItemHandlerHelper.insertItemStacked(handler, stack, false).
            int inserted = ResourceHandlerUtil.insertStacking(receiver, resource, remainingCount, null);

            remainingCount -= inserted;
        }
    }

    private boolean hasEnoughEmptySlots(int neededSlots) {
        int emptyCount = 0;
        for (int i = 0; i < itemHandler.size(); i++) {
            if (itemHandler.getResource(i).isEmpty()) {
                emptyCount++;
                if (emptyCount >= neededSlots) {
                    return true;
                }
            }
        }
        return false;
    }

    private void sync() {
        if(level != null) {
            setChanged(level, getBlockPos(), getBlockState());
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public int getRFPerTick() {
        float mod = 1;

        for (Map.Entry<BlockInWorld, MinerConfigLoader.ModifierConfig> entry : modifierMap.entrySet()) {
            mod *= entry.getValue().energy();
        }

        return (int) (controllerConfig().energyConsumptionPerTick() * mod);
    }

    public int getMaxProgress() {
        float mod = 1;

        for (Map.Entry<BlockInWorld, MinerConfigLoader.ModifierConfig> entry : modifierMap.entrySet()) {
            mod *= entry.getValue().speed();
        }

        // Overheating slows the miner down (HeatApi efficiency 0..1).
        float efficiency = HeatApi.efficiency(heat, kind().heatId);
        if (efficiency > 0f && efficiency < 1f) {
            mod *= efficiency;
        }

        return (int) (controllerConfig().duration() / mod);
    }

    public float getItemModifierMultiplier() {
        float mod = 1;
        for (Map.Entry<BlockInWorld, MinerConfigLoader.ModifierConfig> entry : modifierMap.entrySet()) {
            mod *= entry.getValue().item();
        }
        return mod;
    }

    public float getEnergyModifierMultiplier() {
        float mod = 1;
        for (Map.Entry<BlockInWorld, MinerConfigLoader.ModifierConfig> entry : modifierMap.entrySet()) {
            mod *= entry.getValue().energy();
        }
        return mod;
    }

    public float getSpeedModifierMultiplier() {
        float mod = 1;
        for (Map.Entry<BlockInWorld, MinerConfigLoader.ModifierConfig> entry : modifierMap.entrySet()) {
            mod *= entry.getValue().speed();
        }
        return mod;
    }

    public ItemStack getBoostedStack(ItemStack base) {
        int count = (base.getCount() * (int) getItemModifierMultiplier());
        return base.copyWithCount(count);
    }

    private boolean hasViewOnBedrockOrVoid(BlockPos pos) {
        for (int i = 0; i < 320; i++) {
            BlockPos check = pos.below(i + 1);

            assert level != null;
            if(level.getBlockState(check).is(Blocks.BEDROCK)) return true;

            // propagatesSkylightDown is now precomputed on the BlockState (BlockBehaviour.java:545) and takes no arguments.
            if (level.getBlockState(check).propagatesSkylightDown() || level.isFluidAtPosition(check, (fluidState -> !fluidState.isEmpty()))) continue;

            return false;
        }

        return true;
    }

    private boolean isItemHandlerFull() {
        int size = itemHandler.size();
        if (size == 0) return true;

        if (itemHandler.getAmountAsLong(size - 1) == 0) return false;

        for (int i = 0; i < size; i++) {
            if (itemHandler.getAmountAsLong(i) < itemHandler.getCapacityAsLong(i, itemHandler.getResource(i))) {
                return false;
            }
        }

        return true;
    }

    private List<MinerRecipe> allRecipes() {
        // Level#getRecipeManager() no longer exists; the recipe map lives behind
        // ServerLevel#recipeAccess() (ServerLevel.java:1475) -> RecipeManager#recipeMap()
        // (RecipeManager.java:263) -> RecipeMap#byType (RecipeMap.java:55).
        // The client no longer receives the full recipe list, hence the server-only guard (unchanged behaviour).
        if (!(level instanceof ServerLevel serverLevel)) {
            return new ArrayList<>();
        }

        if (structure == null) {
            return new ArrayList<>();
        }

        int tier = getMinerTier();
        Set<MinerKind> kinds = recipeKinds();

        // union of the kinds of every installed kind modifier (just "ore" for the Void Miner)
        return serverLevel.recipeAccess().recipeMap().byType(MinerRecipe.TYPE)
                .stream()
                .map(RecipeHolder::value)
                .filter(recipe -> kinds.stream().anyMatch(kind -> recipe.appliesTo(kind.id, tier, this.level.dimension())))
                .toList();
    }

    /** Recipe kinds this controller mines: "ore" for the Void Miner, the installed kind modifiers for the laser. */
    public Set<MinerKind> recipeKinds() {
        return kind() == MinerKind.LASER ? activeKinds : EnumSet.of(MinerKind.ORE);
    }

    public Set<MinerKind> getActiveKinds() {
        return activeKinds;
    }

    /** True for a Void Resourceful Laser without any kind modifier installed. */
    public boolean isMissingKindModifier() {
        return kind() == MinerKind.LASER && activeKinds.isEmpty();
    }

    private boolean isItemValid(ItemStack stack, ItemStack handler) {
        return handler.isEmpty() || handler.is(stack.getItem());
    }

    public void drops() {
        SimpleContainer container = new SimpleContainer(itemHandler.size());

        for (int i = 0; i < itemHandler.size(); i++) {
            container.addItem(ItemUtil.getStack(itemHandler, i));
        }

        container.addItem(new ItemStack(this.upgradeItem));

        assert level != null;
        Containers.dropContents(level, worldPosition, container);

        // unused Void Resonator items
        if (!resonator.isEmpty() && resonatorCharges > 0 && resonator.getItem() instanceof ResonatorItem item) {
            int left = resonatorCharges / Math.max(1, item.chargesPerItem());
            if (left > 0) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), resonator.copyWithCount(left));
            }
        }
    }

    public ItemStack getWeightedItem(List<WeightedStack> items, RandomSource random) {
        float totalWeight = ListUtil.getTotalWeight(items);

        float randomValue = random.nextFloat() * totalWeight;

        for (WeightedStack item : items) {
            randomValue -= item.weight;
            if (randomValue <= 0) {
                return item.stack();
            }
        }

        return ItemStack.EMPTY;
    }

    public int getMinerTier() {
        if (structure == null) return 0;
        return MiscUtil.tierMap.getOrDefault(structure.getPath(), 0);
    }

    public int getGemOutput() {
        return MinerConfigLoader.getInstance().getGemOutput(getMinerTier());
    }

    private ItemStack applyGemOutput(ItemStack stack) {
        if (stack.isEmpty() || !CrystalSet.isGem(stack.getItem())) {
            return stack;
        }
        return stack.copyWithCount(getGemOutput());
    }

    @Nullable
    public Direction getExportSide() {
        return exportSide;
    }

    public Direction toggleExportSide(Direction side) {
        exportSide = exportSide == side ? null : side;
        exportCooldown = 0;
        sync();
        return exportSide;
    }

    private void exportToSide() {
        if (level == null || level.isClientSide() || exportSide == null) return;

        ResourceHandler<ItemResource> target = level.getCapability(
                Capabilities.Item.BLOCK,
                worldPosition.relative(exportSide),
                exportSide.getOpposite()
        );
        if (target == null) return;

        int moved = ResourceHandlerUtil.moveStacking(itemHandler, target, resource -> true, Integer.MAX_VALUE, null);
        if (moved > 0) {
            setChanged();
        }
    }

    public void checkStructure(Level pLevel, BlockPos pPos) {
        foundStructure = false;

        if (structure == null) {
            return;
        }

        MultiBlockPattern pattern = MinerMultiblocks.MANAGER.getStructure(structure);
        if (pattern == null) {
            return;
        }

        MultiBlockMatchResult result = pattern.matchesWithResult(pLevel, pPos, Rotation.NONE);
        if (result == null) {
            result = pattern.matchesWithResult(pLevel, pPos, Rotation.CLOCKWISE_90);
        }

        if (result == null) {
            return;
        }

        modifierMap.clear();
        foundStructure = true;
        // Cooling blocks sit in modifier slots but are not ModifierBlocks (counted by HeatApi).
        coolingPower = HeatApi.coolingPower(result.blocks());

        // Void Resourceful Laser: kind modifiers (Stone / Botanic / Mob Drops) in the modifier slots or touching the controller
        if (kind() == MinerKind.LASER) {
            EnumSet<MinerKind> found = EnumSet.noneOf(MinerKind.class);
            for (BlockInWorld block : result.blocks()) {
                if (block.getState().getBlock() instanceof KindModifierBlock kindModifier) found.add(kindModifier.kind());
            }
            for (Direction direction : Direction.values()) {
                if (pLevel.getBlockState(pPos.relative(direction)).getBlock() instanceof KindModifierBlock kindModifier) {
                    found.add(kindModifier.kind());
                }
            }
            if (!found.equals(activeKinds)) {
                activeKinds = found;
                // the set of recipes changed: check the dimension again
                dimensionOK = false;
                if (haltReason == HaltReason.NO_RECIPES_IN_DIMENSION) haltReason = HaltReason.NONE;
            }
        }
        result.blocks().stream()
                .filter(block -> block.getState().getBlock() instanceof ModifierBlock)
                .forEach(block -> {
                    MinerConfigLoader.ModifierConfig modifier = MinerConfigLoader.getInstance().getModifierConfig(block.getState().getBlock());
                    if (!modifierMap.containsKey(block)) {
                        modifierMap.put(block, modifier);
                    }
                });
    }

    public Identifier getStructure() {
        return structure;
    }

    @Override
    public List<BlockPos> structurePositions() {
        if (level == null || structure == null) return List.of();
        MultiBlockPattern pattern = MinerMultiblocks.MANAGER.getStructure(structure);
        if (pattern == null) return List.of();
        MultiBlockMatchResult result = pattern.matchesWithResult(level, worldPosition, Rotation.NONE);
        if (result == null) result = pattern.matchesWithResult(level, worldPosition, Rotation.CLOCKWISE_90);
        return result == null ? List.of() : StructureDeconstructable.positionsOf(result.blocks(), worldPosition);
    }

    public void setAppliedUpgradeItem(Item item) {
        this.upgradeItem = item;
        recalculateStorageFromUpgrades();
        sync();
    }

    public Item getUpgradeItem() {
        return upgradeItem;
    }

    public HaltReason getHaltReason() {
        return haltReason;
    }
}
