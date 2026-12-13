package com.crocodiledentist.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * An axis-aligned box in "voxel" units (1 voxel = 1/32 block). Every face samples a patch of one flat
 * palette cell, one texel per voxel, which gives the pixel-art look of vanilla blocks.
 *
 * <p>Shading is <b>baked into the vertex colours</b> (top bright, sides darker, bottom darkest, plus a soft
 * darkening towards the bottom edge of every side face = fake ambient occlusion). The normals sent to the
 * shader always point up, so the vanilla entity lighting is a constant and the picture looks the same in the
 * world and in the GUI. The baked shade follows the part's tilt (the upper jaw), so the palate and the teeth
 * are lit correctly while the mouth is open.
 */
public final class CrocodileBox {
    public static final float U = 1F / 32F;
    private static final int GRID = 8, CELL = 16, TEX = GRID * CELL;

    /** Light direction (towards the light): above, a bit in front and to the +x side. */
    private static final float LX = 0.301F, LY = 0.823F, LZ = 0.482F;
    private static final float AO_BOTTOM = 0.62F;

    private final float x0, y0, z0, x1, y1, z1;   // block units
    private final int color;
    private final int uOff, vOff;
    private final boolean flat;                   // eyes etc.: no baked shading

    public CrocodileBox(float ax, float ay, float az, float bx, float by, float bz, int color) {
        this.x0 = Math.min(ax, bx) * U; this.x1 = Math.max(ax, bx) * U;
        this.y0 = Math.min(ay, by) * U; this.y1 = Math.max(ay, by) * U;
        this.z0 = Math.min(az, bz) * U; this.z1 = Math.max(az, bz) * U;
        this.color = color;
        this.flat = color == CrocodileModel.EYE_WHITE || color == CrocodileModel.PUPIL
                || color == CrocodileModel.EYE_RED || color == CrocodileModel.SHADOW;
        int h = Float.floatToIntBits(ax * 7F + ay * 13F + az * 17F + bx * 19F + by * 23F + bz * 29F) * 0x9E3779B1;
        this.uOff = (h >>> 8) & 0xFF;
        this.vOff = (h >>> 16) & 0xFF;
    }

    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay) {
        draw(ps, vc, light, overlay, color, 0F, 255);
    }

    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, int col) {
        draw(ps, vc, light, overlay, col, 0F, 255);
    }

    /** Draws with the box's own colour; {@code tiltDeg} is the part's rotation about X (mouth/tongue angle), used only to light it. */
    public void drawTilted(PoseStack ps, VertexConsumer vc, int light, int overlay, float tiltDeg) {
        draw(ps, vc, light, overlay, color, tiltDeg, 255);
    }

    /** @param tiltDeg rotation of this part around the X axis (the mouth angle), used only to light it */
    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, int col, float tiltDeg) {
        draw(ps, vc, light, overlay, col, tiltDeg, 255);
    }

    public void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, int col, float tiltDeg, int alpha) {
        PoseStack.Pose pose = ps.last();
        float sx = (x1 - x0) / U, sy = (y1 - y0) / U, sz = (z1 - z0) / U;
        float a = (float) Math.toRadians(-tiltDeg), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        quad(pose, vc, light, overlay, col, alpha, shade(0, 1, 0, ca, sa), true, sx, sz, 0,
                x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(pose, vc, light, overlay, col, alpha, shade(0, -1, 0, ca, sa), true, sx, sz, 1,
                x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(pose, vc, light, overlay, col, alpha, shade(0, 0, 1, ca, sa), false, sx, sy, 2,
                x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(pose, vc, light, overlay, col, alpha, shade(0, 0, -1, ca, sa), false, sx, sy, 3,
                x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        quad(pose, vc, light, overlay, col, alpha, shade(1, 0, 0, ca, sa), false, sz, sy, 4,
                x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        quad(pose, vc, light, overlay, col, alpha, shade(-1, 0, 0, ca, sa), false, sz, sy, 5,
                x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
    }

    /** Brightness of a face with local normal (nx, ny, nz) after tilting by the part's X rotation. */
    private float shade(float nx, float ny, float nz, float ca, float sa) {
        if (flat) return 1F;
        float ty = ny * ca - nz * sa, tz = ny * sa + nz * ca;
        float d = nx * LX + ty * LY + tz * LZ;
        return Math.max(0.38F, Math.min(1F, 0.62F + 0.42F * d));
    }

    private void quad(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay, int col, int alpha,
                      float shade, boolean horizontal, float w, float h, int salt,
                      float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz) {
        int tw = Math.max(1, Math.min(CELL, Math.round(w)));
        int th = Math.max(1, Math.min(CELL, Math.round(h)));
        int tu = (col % GRID) * CELL + (uOff + salt * 5) % (CELL - tw + 1);
        int tv = (col / GRID) * CELL + (vOff + salt * 3) % (CELL - th + 1);
        float u0 = (tu + 0.02F) / TEX, u1 = (tu + tw - 0.02F) / TEX;
        float v0 = (tv + 0.02F) / TEX, v1 = (tv + th - 0.02F) / TEX;
        // vertical faces get a darker bottom edge (fake ambient occlusion); a/b are the bottom corners
        float low = (horizontal || flat) ? shade : shade * AO_BOTTOM;
        vert(pose, vc, light, overlay, ax, ay, az, u0, v1, low, alpha);
        vert(pose, vc, light, overlay, bx, by, bz, u1, v1, low, alpha);
        vert(pose, vc, light, overlay, cx, cy, cz, u1, v0, shade, alpha);
        vert(pose, vc, light, overlay, dx, dy, dz, u0, v0, shade, alpha);
    }

    private static void vert(PoseStack.Pose pose, VertexConsumer vc, int light, int overlay,
                             float x, float y, float z, float u, float v, float shade, int alpha) {
        int c = Math.max(0, Math.min(255, Math.round(shade * 255F)));
        vc.vertex(pose.pose(), x, y, z)
                .color(c, c, c, alpha)
                .uv(u, v)
                .overlayCoords(overlay)
                .uv2(light)
                .normal(pose.normal(), 0F, 1F, 0F)     // constant up-normal: all shading is baked above
                .endVertex();
    }
}
