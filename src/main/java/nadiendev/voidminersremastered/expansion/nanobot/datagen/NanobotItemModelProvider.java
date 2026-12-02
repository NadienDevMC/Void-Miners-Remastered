package nadiendev.voidminersremastered.expansion.nanobot.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotContent;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Placeholder item models (vanilla netherite textures for the gear, storage upgrade textures for the modules). */
public class NanobotItemModelProvider extends ItemModelProvider {
    public NanobotItemModelProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, VoidMinersRemastered.MODID, helper);
    }

    @Override
    public String getName() {
        return "Void Miners Nanobot Item Models";
    }

    @Override
    protected void registerModels() {
        NanobotContent.ARMOR.forEach((piece, holder) ->
                item(holder.getId().getPath(), "item/generated", ResourceLocation.withDefaultNamespace("item/netherite_" + piece)));
        item(NanobotContent.EXCAVATOR.getId().getPath(), "item/handheld", ResourceLocation.withDefaultNamespace("item/netherite_pickaxe"));
        item(NanobotContent.CAPACITY_MODULE.getId().getPath(), "item/generated",
                ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/storage_upgrade_mk2"));
        item(NanobotContent.AREA_MODULE.getId().getPath(), "item/generated",
                ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "item/storage_upgrade_mk3"));
    }

    private void item(String name, String parent, ResourceLocation texture) {
        withExistingParent(name, ResourceLocation.parse(parent)).texture("layer0", texture);
    }
}
