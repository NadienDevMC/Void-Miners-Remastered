package nadiendev.voidminersremastered.expansion.energy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import nadiendev.voidminersremastered.expansion.energy.block.entity.EnergyMultiblockBE;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Shows the missing blocks of an incomplete energy multiblock as small ghost blocks (sneak + right-click toggles it). */
public class EnergyMultiblockBER<T extends EnergyMultiblockBE> implements BlockEntityRenderer<T> {
    public EnergyMultiblockBER(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T machine, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!machine.showStructure || machine.foundStructure) return;
        Level level = machine.getLevel();
        if (level == null) return;
        EnergyStructure structure = machine.structure();
        if (structure == null) return;

        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        BlockPos origin = machine.getBlockPos();
        Rotation rotation = machine.structureRotation();

        for (EnergyStructure.Part part : structure.parts()) {
            if (part.key() == EnergyStructure.CONTROLLER) continue;
            BlockPos offset = part.offset().rotate(rotation);
            BlockPos target = origin.offset(offset);
            if (structure.accepts(part.key(), level.getBlockState(target))) continue;

            BlockState ghost = structure.stateFor(part.key());
            if (ghost.isAir()) continue;

            pose.pushPose();
            pose.translate(offset.getX() + 0.25f, offset.getY() + 0.25f, offset.getZ() + 0.25f);
            pose.scale(0.5f, 0.5f, 0.5f);
            renderer.renderSingleBlock(ghost, pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    ModelData.EMPTY, RenderType.translucent());
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(T machine) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public boolean shouldRender(T machine, Vec3 cameraPos) {
        return machine.getBlockPos().getCenter().distanceTo(cameraPos) <= 96;
    }
}
