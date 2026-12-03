package nadiendev.voidminersremastered.expansion.energy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import nadiendev.voidminersremastered.expansion.energy.block.entity.EnergyMultiblockBE;
import nadiendev.voidminersremastered.expansion.energy.multiblock.EnergyStructure;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shows the missing blocks of an incomplete energy multiblock as small ghost blocks (sneak + right-click toggles it).
 * Extract/submit pattern of 26.1.2: the missing parts and their resolved models are collected in the extract phase,
 * submit only draws them.
 */
public class EnergyMultiblockBER implements BlockEntityRenderer<EnergyMultiblockBE, EnergyMultiblockBER.GhostState> {
    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

    private final BlockModelResolver resolver;
    /** Resolved models by block state; cleared with the renderer when resources reload. */
    private final Map<BlockState, BlockModelRenderState> models = new HashMap<>();

    public EnergyMultiblockBER(BlockEntityRendererProvider.Context context) {
        this.resolver = context.blockModelResolver();
    }

    @Override
    public GhostState createRenderState() {
        return new GhostState();
    }

    @Override
    public void extractRenderState(EnergyMultiblockBE machine, GhostState state, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTick, cameraPos, crumbling);
        state.ghosts = List.of();

        if (!machine.showStructure || machine.foundStructure) return;
        Level level = machine.getLevel();
        if (level == null) return;
        EnergyStructure structure = machine.structure();
        if (structure == null) return;

        BlockPos origin = machine.getBlockPos();
        Rotation rotation = machine.structureRotation();
        List<Ghost> ghosts = new ArrayList<>();

        for (EnergyStructure.Part part : structure.parts()) {
            if (part.key() == EnergyStructure.CONTROLLER) continue;
            BlockPos offset = part.offset().rotate(rotation);
            BlockPos target = origin.offset(offset);
            if (structure.accepts(part.key(), level.getBlockState(target))) continue;

            BlockState ghost = structure.stateFor(part.key());
            if (ghost.isAir()) continue;

            BlockModelRenderState model = models.computeIfAbsent(ghost, key -> {
                BlockModelRenderState renderState = new BlockModelRenderState();
                resolver.update(renderState, key, DISPLAY_CONTEXT);
                return renderState;
            });
            if (model.isEmpty()) continue;
            ghosts.add(new Ghost(offset, model));
        }
        state.ghosts = ghosts;
    }

    @Override
    public void submit(GhostState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Ghost ghost : state.ghosts) {
            pose.pushPose();
            pose.translate(ghost.offset().getX() + 0.25f, ghost.offset().getY() + 0.25f, ghost.offset().getZ() + 0.25f);
            pose.scale(0.5f, 0.5f, 0.5f);
            ghost.model().submitMultiLayer(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    /** The ghosts extend around the controller, so the unit-cube default would let the frustum cull them. */
    @Override
    public AABB getRenderBoundingBox(EnergyMultiblockBE machine) {
        return AABB.INFINITE;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public boolean shouldRender(EnergyMultiblockBE machine, Vec3 cameraPos) {
        return Vec3.atCenterOf(machine.getBlockPos()).distanceTo(cameraPos) <= 96;
    }

    private record Ghost(BlockPos offset, BlockModelRenderState model) {}

    public static class GhostState extends BlockEntityRenderState {
        private List<Ghost> ghosts = List.of();
    }
}
