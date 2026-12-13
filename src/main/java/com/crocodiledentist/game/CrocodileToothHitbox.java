package com.crocodiledentist.game;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Tooth layout in model space (1 unit = 1 block before the renderer's global scale) plus
 * screen-space picking used by the GUI. Pure math: safe to load on a dedicated server.
 */
public final class CrocodileToothHitbox {
    public static final int COUNT = 12;
    public static final float TOOTH_CY = 0.234375F;   // centre height of an un-pressed tooth (7.5 voxels; red floor top = 5.5)
    public static final float TOOTH_RX = 0.046875F;   // half width: 3 voxels wide, chunky and cute
    public static final float TOOTH_RY = 0.0625F;     // half height: only 4 voxels tall
    public static final float PRESS_DEPTH = 0.09F;    // a pressed tooth sinks ~3 voxels, a stub stays visible

    private static final Vec3[] CENTERS = new Vec3[COUNT];

    /** Teeth sit on a U-shaped path (left side, front, right side), 1 voxel = 1/32 block. */
    private static final float VOXEL = 1F / 32F;
    private static final double SIDE_X = 9.5, Z_BACK = -3.5, Z_FRONT = 12.0;

    static {
        double side = Z_FRONT - Z_BACK, front = 2 * SIDE_X, len = 2 * side + front;
        for (int i = 0; i < COUNT; i++) {
            double t = len * i / (COUNT - 1);
            double x, z;
            if (t <= side) { x = -SIDE_X; z = Z_BACK + t; }
            else if (t <= side + front) { x = -SIDE_X + (t - side); z = Z_FRONT; }
            else { x = SIDE_X; z = Z_FRONT - (t - side - front); }
            CENTERS[i] = new Vec3(x * VOXEL, TOOTH_CY, z * VOXEL);
        }
    }

    private CrocodileToothHitbox() {}

    public static Vec3 center(int i) {
        return CENTERS[i];
    }

    /**
     * @param modelToGui matrix mapping model space to GUI pixel coordinates (orthographic GUI projection)
     * @param scale      pixels per model unit
     * @return index of the tooth under the mouse (nearest to its centre), or -1
     */
    public static int pick(Matrix4f modelToGui, double mx, double my, float scale) {
        int best = -1;
        double bestD = Double.MAX_VALUE;
        Vector3f v = new Vector3f();
        for (int i = 0; i < COUNT; i++) {
            Vec3 c = CENTERS[i];
            v.set((float) c.x, (float) c.y, (float) c.z);
            modelToGui.transformPosition(v);
            double dx = (mx - v.x) / (0.06 * scale);
            double dy = (my - v.y) / (0.075 * scale);
            double d = dx * dx + dy * dy;
            if (d <= 1.0 && d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }
}
