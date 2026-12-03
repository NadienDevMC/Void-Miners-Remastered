package nadiendev.voidminersremastered.expansion.nanobot.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import nadiendev.voidminersremastered.expansion.nanobot.block.entity.NanobotBeaconBE;
import nadiendev.voidminersremastered.expansion.nanobot.multiblock.NanobotMultiblocks;
import nadiendev.voidminersremastered.util.MiscUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Beam while the beacon works, ghost structure guide while showStructure is on (sneak + right click).
 * 26.1.2 extract/submit version (see MinerControllerBER / SolarControllerBER for the pattern): the ghost blocks are
 * resolved to {@link BlockModelRenderState}s once per structure and cached.
 */
public class NanobotBeaconBER implements BlockEntityRenderer<NanobotBeaconBE, NanobotBeaconBER.NanobotBeaconRenderState> {
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();

    private static final float BEAM_LENGTH = 256f;
    private static final float BEAM_WIDTH = 0.2f;
    private static final float BLOCK_SCALE = 0.5f;

    private final BlockModelResolver blockModelResolver;

    private String cachedStructure;
    private List<PreviewBlock> cachedPreview = List.of();

    public NanobotBeaconBER(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    @Override
    public NanobotBeaconRenderState createRenderState() {
        return new NanobotBeaconRenderState();
    }

    @Override
    public void extractRenderState(NanobotBeaconBE beacon, NanobotBeaconRenderState state, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(beacon, state, partialTick, cameraPosition, breakProgress);

        state.renderBeam = false;
        state.preview = List.of();
        if (beacon.getLevel() == null) return;

        if (beacon.foundStructure && beacon.working) {
            long gameTime = beacon.getLevel().getGameTime();
            float angle = (float) Math.floorMod(gameTime, 80) + partialTick;
            BlockPos center = beacon.getCenterOffset();
            state.renderBeam = true;
            state.beamAngle = angle * 4.5f;
            state.beamX = center.getX() + 0.5f;
            state.beamZ = center.getZ() + 0.5f;
            state.beamColor = beacon.getBeamColor();
            return;
        }

        if (!beacon.showStructure) return;
        Identifier structure = beacon.getStructure();
        if (structure == null) return;
        state.preview = resolvePreview(structure.toString());
    }

    @Override
    public void submit(NanobotBeaconRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.renderBeam) {
            pose.pushPose();
            // the beam rises from the cap on top of the controller
            pose.translate(state.beamX, 1, state.beamZ);
            pose.mulPose(Axis.YP.rotationDegrees(state.beamAngle));
            submitBeam(pose, collector, state.beamColor);
            pose.popPose();
            return;
        }

        for (PreviewBlock block : state.preview) {
            pose.pushPose();
            pose.translate(block.x(), block.y(), block.z());
            pose.translate(0.5f, 0.5f, 0.5f);
            pose.scale(BLOCK_SCALE, BLOCK_SCALE, BLOCK_SCALE);
            pose.translate(-0.5f, -0.5f, -0.5f);
            block.model().submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ preview cache

    private synchronized List<PreviewBlock> resolvePreview(String structure) {
        if (structure.equals(cachedStructure)) return cachedPreview;

        List<List<List<BlockState>>> blocks = MiscUtil.structureMap.get(structure);
        List<PreviewBlock> preview = new ArrayList<>();
        if (blocks != null && !blocks.isEmpty()) {
            Map<BlockState, BlockModelRenderState> resolved = new HashMap<>();
            for (int layer = 0; layer < blocks.size(); layer++) {
                List<List<BlockState>> rows = blocks.get(layer);
                for (int row = 0; row < rows.size(); row++) {
                    List<BlockState> columns = rows.get(row);
                    for (int col = 0; col < columns.size(); col++) {
                        BlockState state = columns.get(col);
                        if (state.isAir()) continue;
                        BlockModelRenderState model = resolved.computeIfAbsent(state, blockState -> {
                            BlockModelRenderState renderState = new BlockModelRenderState();
                            blockModelResolver.update(renderState, blockState, BLOCK_DISPLAY_CONTEXT);
                            return renderState;
                        });
                        if (model.isEmpty()) continue;
                        BlockPos offset = NanobotMultiblocks.cellOffset(blocks, layer, row, col);
                        preview.add(new PreviewBlock(offset.getX(), offset.getY(), offset.getZ(), model));
                    }
                }
            }
        }
        cachedStructure = structure;
        cachedPreview = List.copyOf(preview);
        return cachedPreview;
    }

    // ------------------------------------------------------------------ beam geometry

    private static void submitBeam(PoseStack pose, SubmitNodeCollector collector, int color) {
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90 * i));
            pose.pushPose();
            pose.translate(-BEAM_WIDTH / 2, 0, -BEAM_WIDTH / 2);
            collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> quad(buffer, p, color));
            pose.popPose();
            pose.popPose();
        }
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int color) {
        consumer.addVertex(pose, 0, 1, 0).setColor(color).setUv(0, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose, 0, BEAM_LENGTH, 0).setColor(color).setUv(0, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose, BEAM_WIDTH, BEAM_LENGTH, 0).setColor(color).setUv(1, 1)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
        consumer.addVertex(pose, BEAM_WIDTH, 1, 0).setColor(color).setUv(1, 0)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
    }

    // ------------------------------------------------------------------ contract

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(NanobotBeaconBE beacon, Vec3 cameraPos) {
        return Vec3.atCenterOf(beacon.getBlockPos()).distanceTo(cameraPos) <= 128;
    }

    @Override
    public AABB getRenderBoundingBox(NanobotBeaconBE beacon) {
        return AABB.INFINITE;
    }

    // ------------------------------------------------------------------ state types

    private record PreviewBlock(int x, int y, int z, BlockModelRenderState model) {}

    public static class NanobotBeaconRenderState extends BlockEntityRenderState {
        public boolean renderBeam;
        public float beamAngle;
        public float beamX;
        public float beamZ;
        public int beamColor;
        public List<PreviewBlock> preview = List.of();
    }
}
