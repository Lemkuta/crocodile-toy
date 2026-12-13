package com.crocodiledentist.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Renders the held / inventory / dropped item with the same 3D model as the block. */
public class CrocodileItemRenderer extends BlockEntityWithoutLevelRenderer {
    public CrocodileItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        CrocodileModel.State s = new CrocodileModel.State();
        s.mouthDeg = 34F;
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5 + CrocodileToyRenderer.Z_SHIFT);
        ps.scale(CrocodileToyRenderer.SCALE, CrocodileToyRenderer.SCALE, CrocodileToyRenderer.SCALE);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(CrocodileModel.TEXTURE));
        CrocodileModel.render(ps, vc, light, OverlayTexture.NO_OVERLAY, s);
        ps.popPose();
    }
}
