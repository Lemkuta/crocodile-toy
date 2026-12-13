package com.crocodiledentist.client;

import com.crocodiledentist.block.CrocodileToyBlock;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/** Draws the toy in the world, including the lunge towards the victim. */
public class CrocodileToyRenderer implements BlockEntityRenderer<CrocodileToyBlockEntity> {
    public static final float SCALE = 0.66F;
    public static final float Z_SHIFT = 0.22F;

    public CrocodileToyRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CrocodileToyBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return;
        Direction facing = be.getBlockState().getValue(CrocodileToyBlock.FACING);
        CrocodileAnimation.Pose pose = CrocodileAnimation.compute(be, pt);

        float baseYaw = -facing.toYRot();
        float yaw = baseYaw + Mth.wrapDegrees(pose.targetYaw - baseYaw) * pose.faceBlend;

        // soft contact shadow on the floor; it stays on the block and fades while the croc lunges away
        float away = (float) pose.offset.length();
        int shadowAlpha = Math.round(150F * (1F - Mth.clamp(away / 0.6F, 0F, 1F)));
        if (shadowAlpha > 3) {
            VertexConsumer sv = buf.getBuffer(RenderType.entityTranslucent(CrocodileModel.TEXTURE));
            ps.pushPose();
            ps.translate(0.5, 0.004, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(baseYaw));
            ps.translate(0, 0, Z_SHIFT);
            ps.scale(SCALE, SCALE, SCALE);
            CrocodileModel.renderShadow(ps, sv, light, OverlayTexture.NO_OVERLAY, shadowAlpha);
            ps.popPose();
        }

        ps.pushPose();
        ps.translate(0.5 + pose.offset.x, pose.offset.y, 0.5 + pose.offset.z);
        ps.translate(0, 0.2, 0);                       // rotate around the body centre, not the floor
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.mulPose(Axis.XP.rotationDegrees(pose.pitch));
        ps.translate(0, -0.2, Z_SHIFT);
        ps.scale(SCALE, SCALE, SCALE);

        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(CrocodileModel.TEXTURE));
        CrocodileModel.render(ps, vc, light, OverlayTexture.NO_OVERLAY, pose.model);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(CrocodileToyBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
