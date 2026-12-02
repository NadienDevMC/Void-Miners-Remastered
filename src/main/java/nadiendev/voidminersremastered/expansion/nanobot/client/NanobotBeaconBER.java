package nadiendev.voidminersremastered.expansion.nanobot.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.expansion.nanobot.multiblock.NanobotMultiblocks;
import nadiendev.voidminersremastered.util.MiscUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/** Beam while the beacon works, ghost structure guide while showStructure is on (sneak + right click). */
public class NanobotBeaconBER implements BlockEntityRenderer<NanobotBeaconBE> {
    public NanobotBeaconBER(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NanobotBeaconBE beacon, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (beacon.getLevel() == null) return;

        if (beacon.foundStructure && beacon.working) {
            long gameTime = beacon.getLevel().getGameTime();
            float angle = (float) Math.floorMod(gameTime, 80) + partialTick;
            pose.pushPose();
            // the beam rises from the cap on top of the controller
            BlockPos center = beacon.getCenterOffset();
            pose.translate(center.getX() + 0.5f, 1, center.getZ() + 0.5f);
            pose.mulPose(Axis.YP.rotationDegrees(angle * 4.5f));
            renderBeam(buffer.getBuffer(RenderType.gui()), pose, beacon.getBeamColor(), 256, 0.2f);
            pose.popPose();
            return;
        }

        if (!beacon.showStructure) return;
        ResourceLocation structure = beacon.getStructure();
        if (structure == null) return;
        List<List<List<BlockState>>> blocks = MiscUtil.structureMap.get(structure.toString());
        if (blocks == null || blocks.isEmpty()) return;

        float scale = 0.5f;

        for (int layer = 0; layer < blocks.size(); layer++) {
            List<List<BlockState>> rows = blocks.get(layer);
            for (int row = 0; row < rows.size(); row++) {
                List<BlockState> columns = rows.get(row);
                for (int col = 0; col < columns.size(); col++) {
                    BlockState state = columns.get(col);
                    if (state.isAir()) continue;
                    pose.pushPose();
                    BlockPos offset = NanobotMultiblocks.cellOffset(blocks, layer, row, col);
                    pose.translate(offset.getX(), offset.getY(), offset.getZ());
                    pose.translate(0.5f, 0.5f, 0.5f);
                    pose.scale(scale, scale, scale);
                    pose.translate(-0.5f, -0.5f, -0.5f);
                    renderBlock(state, pose, buffer);
                    pose.popPose();
                }
            }
        }
    }

    private void renderBlock(BlockState state, PoseStack pose, MultiBufferSource buffer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        BlockRenderDispatcher dispatcher = minecraft.getBlockRenderer();
        dispatcher.renderSingleBlock(state, pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                dispatcher.getBlockModel(state).getModelData(minecraft.level, BlockPos.ZERO, state, ModelData.EMPTY),
                RenderType.translucent());
    }

    private void renderBeam(VertexConsumer consumer, PoseStack pose, int color, float length, float width) {
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90 * i));
            pose.translate(-width / 2, 0, -width / 2);
            quad(consumer, pose, color, length, width);
            pose.popPose();
        }
    }

    private void quad(VertexConsumer consumer, PoseStack pose, int color, float length, float width) {
        consumer.addVertex(pose.last().pose(), 0, 1, 0).setColor(color).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose.last().pose(), 0, length, 0).setColor(color).setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose.last().pose(), width, length, 0).setColor(color).setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose.last().pose(), width, 1, 0).setColor(color).setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 0, 1);
    }

    @Override
    public boolean shouldRenderOffScreen(NanobotBeaconBE beacon) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(NanobotBeaconBE beacon, Vec3 cameraPos) {
        return beacon.getBlockPos().getCenter().distanceTo(cameraPos) <= 128;
    }
}
