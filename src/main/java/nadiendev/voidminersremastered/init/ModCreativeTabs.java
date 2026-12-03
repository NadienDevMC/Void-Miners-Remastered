package nadiendev.voidminersremastered.init;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.creative.FractalSubTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, VoidMinersRemastered.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> VOIDMINERS =
        CREATIVE_MODE_TABS.register("voidminers", () ->
            CreativeModeTab.builder()
                .title(Component.translatable("creativetab.voidminersremastered.title"))
                .icon(() -> new ItemStack(ModBlocks.FRAME_BASE.get()))
                // Fractal sub-tabs (General, Solar Panels, ...) fill the parent so search still lists everything.
                .displayItems(FractalSubTabs::fillParent)
                .build()
        );
}
