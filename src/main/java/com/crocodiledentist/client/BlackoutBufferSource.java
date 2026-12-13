package com.crocodiledentist.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * Wraps a buffer source so everything drawn through it is darkened to (almost) black.
 * Used to render the bitten player; text (name tags) is left untouched.
 */
public final class BlackoutBufferSource implements MultiBufferSource {
    private final MultiBufferSource delegate;

    public BlackoutBufferSource(MultiBufferSource delegate) {
        this.delegate = delegate;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        VertexConsumer inner = delegate.getBuffer(type);
        return type.toString().contains("text") ? inner : new Dark(inner);
    }

    private static final class Dark implements VertexConsumer {
        private static final float K = 0.06F;
        private final VertexConsumer d;

        Dark(VertexConsumer d) { this.d = d; }

        @Override public VertexConsumer vertex(double x, double y, double z) { d.vertex(x, y, z); return this; }
        @Override public VertexConsumer color(int r, int g, int b, int a) { d.color((int) (r * K), (int) (g * K), (int) (b * K), a); return this; }
        @Override public VertexConsumer uv(float u, float v) { d.uv(u, v); return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { d.overlayCoords(u, v); return this; }
        @Override public VertexConsumer uv2(int u, int v) { d.uv2(u, v); return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { d.normal(x, y, z); return this; }
        @Override public void endVertex() { d.endVertex(); }
        @Override public void defaultColor(int r, int g, int b, int a) { d.defaultColor((int) (r * K), (int) (g * K), (int) (b * K), a); }
        @Override public void unsetDefaultColor() { d.unsetDefaultColor(); }
    }
}
