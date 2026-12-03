package nadiendev.voidminersremastered.event;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.config.FeatureConfig;
import nadiendev.voidminersremastered.world.block.entity.StructureDeconstructable;
import nadiendev.voidminersremastered.world.item.StructureDeconstructorItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Lets the Structure Deconstructor act before the controllers' own right-click behaviour (GUIs, status messages). */
@EventBusSubscriber(modid = VoidMinersRemastered.MODID)
public class StructureDeconstructorEvents {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof StructureDeconstructorItem item)) return;
        if (!FeatureConfig.isItemEnabled(stack.getItem())) return; // FeatureGuardEvents reports it
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof StructureDeconstructable)) return;

        event.setCanceled(true);
        event.setCancellationResult(event.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER);
        if (event.getLevel() instanceof ServerLevel level) item.use(level, event.getPos(), event.getEntity());
    }
}
