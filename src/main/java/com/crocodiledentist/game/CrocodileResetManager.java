package com.crocodiledentist.game;

import com.crocodiledentist.CrocodileSoundRegistry;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Drives the RESETTING phase: mouth opens, teeth pop back one by one, new round starts. */
public final class CrocodileResetManager {
    private CrocodileResetManager() {}

    public static void tick(ServerLevel level, CrocodileToyBlockEntity be, int t) {
        Vec3 c = Vec3.atCenterOf(be.getBlockPos());
        if (t == 0) {
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.MOUTH_OPEN, 0.9F, 1.0F);
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOY_MECHANISM, 0.7F, 1.1F);
        }
        int rel = t - CrocodileGameManager.RESET_TEETH_START;
        if (rel >= 0 && rel % CrocodileGameManager.RESET_TEETH_INTERVAL == 0) {
            int k = rel / CrocodileGameManager.RESET_TEETH_INTERVAL;
            if (k < CrocodileToothHitbox.COUNT && be.isPressed(k)) {
                be.clearPressed(k);
                CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOOTH_POP, 0.8F, 0.85F + 0.04F * k);
            }
        }
        if (t >= CrocodileGameManager.RESET_TICKS) {
            be.finishReset(level);
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.ROUND_START, 1.0F, 1.0F);
        }
    }
}
