package com.crocodiledentist.game;

import com.crocodiledentist.CrocodileConfig;
import com.crocodiledentist.CrocodileSoundRegistry;
import com.crocodiledentist.block.CrocodileToyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative game logic. Everything here runs on the logical server only; clients just render
 * the synced state. Packets are processed on the server thread, so presses are naturally serialised.
 */
public final class CrocodileGameManager {
    // ---- BITING timeline (ticks since state start). The client animation uses the same numbers.
    public static final int FREEZE_TICKS = 10;
    public static final int OPEN_AT = 10;
    public static final int LUNGE_START = 14;
    public static final int LUNGE_END = 34;
    public static final int BITE_AT = 36;
    public static final int BITE_TOTAL = 58;
    // ---- RETURNING / RESETTING
    public static final int RETURN_TICKS = 28;
    public static final int RESET_TEETH_START = 12;
    public static final int RESET_TEETH_INTERVAL = 2;
    public static final int RESET_TICKS = 44;

    private CrocodileGameManager() {}

    public static void handlePress(ServerPlayer player, BlockPos pos, int tooth) {
        ServerLevel level = player.serverLevel();
        if (tooth < 0 || tooth >= CrocodileToothHitbox.COUNT) return;
        if (!level.hasChunkAt(pos)) return;
        BlockEntity raw = level.getBlockEntity(pos);
        if (!(raw instanceof CrocodileToyBlockEntity be)) return;
        double max = CrocodileConfig.MAX_PLAY_DISTANCE.get();
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > max * max) return;
        if (!player.isAlive() || player.isSpectator()) return;
        if (!be.getState().acceptsPresses()) return;     // locked: ignore (lag-safe)
        if (be.isPressed(tooth)) return;                 // no double presses

        long now = level.getGameTime();
        Vec3 c = Vec3.atCenterOf(pos);
        be.press(tooth);

        if (tooth == be.getDangerTooth()) {
            be.startBite(player.getUUID(), player.getEyePosition(), now);
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOOTH_CLICK, 1.0F, 0.7F);
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOY_MECHANISM, 1.0F, 1.0F);
            Component msg = Component.translatable("message.crocodiledentist.bitten", player.getDisplayName());
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(c) < 24 * 24) p.displayClientMessage(msg, true);
            }
        } else {
            be.setStateIfDifferent(CrocodileGameState.PLAYING, now);
            float pitch = 0.9F + level.random.nextFloat() * 0.25F;
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOOTH_CLICK, 0.9F, pitch);
            CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOOTH_PLASTIC, 0.8F, pitch + 0.1F);
        }
    }

    public static void handleView(ServerPlayer player, BlockPos pos, boolean open) {
        ServerLevel level = player.serverLevel();
        if (!level.hasChunkAt(pos)) return;
        if (level.getBlockEntity(pos) instanceof CrocodileToyBlockEntity be) {
            if (open) be.addViewer(player.getUUID(), level.getGameTime());
            else be.removeViewer(player.getUUID());
        }
    }

    public static void serverTick(ServerLevel level, CrocodileToyBlockEntity be) {
        long now = level.getGameTime();
        be.pruneViewers(level, now);
        int t = (int) Math.max(0, now - be.getStateStart());
        Vec3 c = Vec3.atCenterOf(be.getBlockPos());
        switch (be.getState()) {
            case BITING -> {
                if (t == OPEN_AT) CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.MOUTH_OPEN, 1.2F, 1.2F);
                if (t == BITE_AT) {
                    CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.MOUTH_CLOSE, 1.0F, 1.0F);
                    CrocodileEffectManager.playBiteEffects(level, be);
                }
                if (t >= BITE_TOTAL) {
                    be.setStateIfDifferent(CrocodileGameState.RETURNING, now);
                    CrocodileEffectManager.play(level, c, CrocodileSoundRegistry.TOY_MECHANISM, 0.8F, 1.3F);
                }
            }
            case RETURNING -> {
                if (t >= RETURN_TICKS) be.setStateIfDifferent(CrocodileGameState.RESETTING, now);
            }
            case RESETTING -> CrocodileResetManager.tick(level, be, t);
            default -> { }
        }
    }
}
