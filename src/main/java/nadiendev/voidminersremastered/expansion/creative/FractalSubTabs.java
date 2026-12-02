package nadiendev.voidminersremastered.expansion.creative;

import de.dafuqs.fractal.api.CreativeSubTab;
import de.dafuqs.fractal.interfaces.ICreativeTabParent;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.init.ModBlocks;
import nadiendev.voidminersremastered.init.ModCreativeTabs;
import nadiendev.voidminersremastered.init.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Registers one Fractal sub-tab per {@link CreativeCategory} on the VoidMiners creative tab. */
public final class FractalSubTabs {
    private FractalSubTabs() {}

    /** Every item of the mod whose feature is enabled (disabled features stay hidden). */
    private static Set<Item> enabledItems() {
        Set<Item> items = new LinkedHashSet<>();
        ModItems.ITEMS.getEntries().forEach(entry -> items.add(entry.get()));
        ModBlocks.BLOCKS.getEntries().forEach(entry -> items.add(entry.get().asItem()));
        items.removeIf(item -> item == Items.AIR || !FeatureConfig.isItemEnabled(item));
        return items;
    }

    /** Called after the parent tab exists (commonSetup). */
    public static void register() {
        CreativeModeTab parent = ModCreativeTabs.VOIDMINERS.get();
        Set<Item> enabled = enabledItems();
        for (CreativeCategory category : CreativeCategory.values()) {
            // A category without any enabled item (its features are off in voidminers-features.json5) gets no sub-tab.
            boolean hasItems = enabled.stream().anyMatch(item -> CreativeCategories.of(item) == category);
            if (!hasItems && category != CreativeCategory.GENERAL) {
                continue;
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, category.id);
            CreativeSubTab.SUBTABS.add(new CategorySubTab(parent, id, category));
        }
    }

    /** Display items of the parent tab: all sub-tabs together, so the search tab still finds everything. */
    public static void fillParent(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output output) {
        List<CreativeSubTab> children = ((ICreativeTabParent) (Object) ModCreativeTabs.VOIDMINERS.get()).fractal$getChildren();
        if (children.isEmpty()) {
            enabledItems().forEach(output::accept);
            return;
        }
        Set<ItemStack> added = ItemStackLinkedSet.createTypeAndComponentsSet();
        for (CreativeSubTab child : children) {
            child.buildContents(params);
            Collection<ItemStack> stacks = child.getDisplayItems();
            for (ItemStack stack : stacks) {
                if (added.add(stack)) {
                    output.accept(stack);
                }
            }
        }
    }

    private static final class CategorySubTab extends CreativeSubTab {
        private final CreativeCategory category;

        CategorySubTab(CreativeModeTab parent, ResourceLocation id, CreativeCategory category) {
            super(parent, id, category.title(), (params, output) -> {
                for (Item item : enabledItems()) {
                    if (CreativeCategories.of(item) == category) {
                        output.accept(item);
                    }
                }
            }, DEFAULT_STYLE);
            this.category = category;
        }

        @Override
        public ItemStack getIconItem() {
            return category.icon();
        }
    }
}
