package nadiendev.voidminersremastered.expansion.nanobot.item;

import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

import java.util.List;
import java.util.function.Consumer;

/**
 * Nanite Excavator: pickaxe + axe + shovel + hoe in one FE-powered tool with area mining
 * (radius = base + Excavation Lattice modules, sneak for a single block). Never breaks; without energy it mines like a fist.
 */
public class NaniteExcavatorItem extends Item implements NaniteGear {
    private static final ToolMaterial MATERIAL = ToolMaterial.NETHERITE;

    public NaniteExcavatorItem(Properties properties) {
        super(properties
                .component(DataComponents.TOOL, createTool())
                .enchantable(15)
                .attributes(createAttributes(NanobotConfig.get().EXCAVATOR_ATTACK_DAMAGE - 5f, -2.8f)));
    }

    private static Tool createTool() {
        HolderGetter<Block> blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        float speed = NanobotConfig.get().EXCAVATOR_MINING_SPEED;
        return new Tool(List.of(
                Tool.Rule.deniesDrops(blocks.getOrThrow(BlockTags.INCORRECT_FOR_NETHERITE_TOOL)),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_AXE), speed),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), speed),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_HOE), speed)
        ), 1.0f, 0, true);
    }

    /** Same numbers as the 1.21.1 DiggerItem.createAttributes(Tiers.NETHERITE, baseDamage, baseSpeed). */
    private static ItemAttributeModifiers createAttributes(float baseDamage, float baseSpeed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, baseDamage + MATERIAL.attackDamageBonus(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, baseSpeed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public int baseCapacity() {
        return NanobotConfig.get().EXCAVATOR_ENERGY_CAPACITY;
    }

    @Override
    public String featureKey() {
        return "nanobot_gear.excavator";
    }

    @Override
    public boolean acceptsAreaModules() {
        return true;
    }

    /** True if the tool is enabled and has energy for at least one block. */
    public boolean isPowered(ItemStack stack) {
        return FeatureConfig.isEnabled(featureKey()) && NaniteGear.energy(stack) >= NanobotConfig.get().EXCAVATOR_ENERGY_PER_BLOCK;
    }

    /** Area radius (0 = single block). */
    public int areaRadius(ItemStack stack) {
        return Math.max(0, NanobotConfig.get().EXCAVATOR_BASE_AREA_RADIUS + NaniteGear.areaModules(stack));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!isPowered(stack)) return 1.0f;
        return super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return FeatureConfig.isEnabled(featureKey()) && super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0f && FeatureConfig.isEnabled(featureKey())) {
            NaniteGear.consume(stack, NanobotConfig.get().EXCAVATOR_ENERGY_PER_BLOCK);
        }
        return true;
    }

    @Override
    public boolean canPerformAction(ItemInstance instance, ItemAbility itemAbility) {
        if (!(instance instanceof ItemStack stack) || !isPowered(stack)) return false;
        return itemAbility == ItemAbilities.SHOVEL_DIG
                || itemAbility == ItemAbilities.SHOVEL_DOUSE
                || itemAbility == ItemAbilities.AXE_DIG;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return NaniteGear.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        int radius = areaRadius(stack);
        int size = radius * 2 + 1;
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_excavator.area", size, size).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_excavator.cost", NanobotConfig.get().EXCAVATOR_ENERGY_PER_BLOCK).withStyle(ChatFormatting.YELLOW));
        int areaModules = NaniteGear.areaModules(stack);
        if (areaModules > 0) {
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.nanite_gear.area_modules",
                    areaModules, NanobotConfig.get().MAX_AREA_MODULES).withStyle(ChatFormatting.AQUA));
        }
        NaniteGear.appendEnergyTooltip(stack, tooltipAdder);
        if (!FeatureConfig.isEnabled(featureKey())) {
            tooltipAdder.accept(Component.translatable("tooltip.voidminersremastered.feature_disabled").withStyle(ChatFormatting.RED));
        }
        super.appendHoverText(stack, context, display, tooltipAdder, flag);
    }
}
