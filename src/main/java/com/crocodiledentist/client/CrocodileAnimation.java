package com.crocodiledentist.client;

import com.crocodiledentist.block.CrocodileToyBlockEntity;
import com.crocodiledentist.game.CrocodileGameManager;
import com.crocodiledentist.game.CrocodileGameState;
import com.crocodiledentist.game.CrocodileToothHitbox;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Pure client-side animation: a deterministic function of (synced state, ticks since the state began).
 * No animation data is ever sent over the network; the timeline constants come from CrocodileGameManager
 * so the sounds the server plays line up with what the client draws.
 */
public final class CrocodileAnimation {
    public static final float IDLE_MOUTH = 48F;
    public static final float WIDE_MOUTH = 84F;
    public static final float RETURN_MOUTH = 30F;

    /** Everything the renderer needs for one frame. */
    public static final class Pose {
        public final CrocodileModel.State model = new CrocodileModel.State();
        public Vec3 offset = Vec3.ZERO;     // world-space offset from the block centre
        public float faceBlend = 0F;        // 0 = facing the block's direction, 1 = facing the victim
        public float targetYaw = 0F;        // degrees, YP rotation that points +Z at the victim
        public float pitch = 0F;            // degrees, XP rotation (negative = nose up)
        public float lean = 0F;
    }

    private CrocodileAnimation() {}

    public static Pose compute(CrocodileToyBlockEntity be, float pt) {
        Pose p = new Pose();
        Level level = be.getLevel();
        if (level == null) return p;
        CrocodileModel.State m = p.model;
        double now = level.getGameTime() + pt;
        CrocodileGameState st = be.getState();
        float t = (float) Math.max(0, now - be.getStateStart());

        be.updateToothAnim();
        System.arraycopy(be.toothPress, 0, m.toothPress, 0, CrocodileToothHitbox.COUNT);
        m.pressedMask = be.getPressedMask();
        m.danger = be.getDangerTooth();
        m.revealDanger = st.isLocked();

        // idle life: blink + pupils drifting
        double clock = now;
        float phase = (float) (clock % 110.0);
        m.blink = phase > 104F ? 1F - Mth.sin((phase - 104F) / 6F * Mth.PI) : 1F;
        m.lookX = Mth.sin((float) clock * 0.045F) * 0.018F;
        m.lookY = Mth.sin((float) clock * 0.031F) * 0.008F;
        m.mouthDeg = IDLE_MOUTH;

        switch (st) {
            case READY, PLAYING -> m.tongueDeg = 2F + Mth.sin((float) clock * 0.07F) * 2F;
            case BITING -> biting(be, p, t, pt);
            case RETURNING -> returning(be, p, t, pt);
            case RESETTING -> resetting(p, t);
        }
        return p;
    }

    // ------------------------------------------------------------------ BITING
    private static void biting(CrocodileToyBlockEntity be, Pose p, float t, float pt) {
        CrocodileModel.State m = p.model;
        final int OPEN = CrocodileGameManager.OPEN_AT, LS = CrocodileGameManager.LUNGE_START,
                LE = CrocodileGameManager.LUNGE_END, BITE = CrocodileGameManager.BITE_AT;

        // 1-2) freeze + shocked eyes
        float shock = Mth.clamp(t / 3F, 0F, 1F);
        m.eyeScale = 1F + 0.35F * shock;
        m.pupilScale = 1F - 0.45F * shock;
        m.blink = 1F;
        m.lookX = 0F; m.lookY = 0F;
        float shake = t < OPEN ? 0.006F : 0F;

        // 3) mouth flies open, then 6) snaps shut exactly at BITE
        if (t < OPEN) m.mouthDeg = IDLE_MOUTH;
        else if (t < OPEN + 6) m.mouthDeg = Mth.lerp(ease((t - OPEN) / 6F), IDLE_MOUTH, WIDE_MOUTH);
        else if (t < BITE - 4) m.mouthDeg = WIDE_MOUTH;
        else if (t < BITE) m.mouthDeg = Mth.lerp(ease((t - (BITE - 4)) / 4F), WIDE_MOUTH, 0F);
        else m.mouthDeg = 0F;
        m.tongueDeg = t < BITE ? 14F : 0F;

        // 4-5) lunge towards the victim, with a jump arc
        float f = Mth.clamp((t - LS) / (float) (LE - LS), 0F, 1F);
        float s = smooth(f);
        aimAt(be, p, pt, Mth.clamp((t - OPEN) / 8F, 0F, 1F), s, 0.5F * Mth.sin(Mth.PI * f));

        // hold on the victim's face, shaking
        if (t >= BITE) {
            float k = t - BITE;
            float amp = 0.035F * Math.max(0F, 1F - k / 20F);
            p.offset = p.offset.add(Mth.sin(k * 2.9F) * amp, Mth.sin(k * 3.7F) * amp * 0.6F, Mth.cos(k * 3.1F) * amp);
            m.eyeScale = 1.25F; m.pupilScale = 0.5F;
        }
        if (shake > 0F) p.offset = p.offset.add(Mth.sin(t * 6F) * shake, 0, Mth.cos(t * 5F) * shake);
    }

    // ------------------------------------------------------------------ RETURNING
    private static void returning(CrocodileToyBlockEntity be, Pose p, float t, float pt) {
        CrocodileModel.State m = p.model;
        float f = Mth.clamp(t / CrocodileGameManager.RETURN_TICKS, 0F, 1F);
        m.mouthDeg = Mth.lerp(ease(Mth.clamp(t / 8F, 0F, 1F)), 0F, RETURN_MOUTH);
        m.eyeScale = Mth.lerp(f, 1.2F, 1F);
        m.pupilScale = Mth.lerp(f, 0.55F, 1F);
        m.tongueDeg = 6F;
        // fly back along the same line, turn back to the original heading over the second half
        aimAt(be, p, pt, 1F - ease(Mth.clamp((f - 0.35F) / 0.65F, 0F, 1F)), 1F - smooth(f), 0.45F * Mth.sin(Mth.PI * f));
        if (f >= 1F) { p.offset = Vec3.ZERO; p.faceBlend = 0F; p.pitch = 0F; }
    }

    // ------------------------------------------------------------------ RESETTING
    private static void resetting(Pose p, float t) {
        CrocodileModel.State m = p.model;
        float f = Mth.clamp(t / 16F, 0F, 1F);
        m.mouthDeg = Mth.lerp(ease(f), RETURN_MOUTH, IDLE_MOUTH);
        m.eyeScale = 1F; m.pupilScale = 1F;
        m.tongueDeg = Mth.lerp(f, 6F, 2F);
    }

    // ------------------------------------------------------------------ helpers
    /** Computes the offset/heading needed to put the jaws at the victim's face, scaled by {@code reach}. */
    private static void aimAt(CrocodileToyBlockEntity be, Pose p, float pt, float faceBlend, float reach, float arc) {
        BlockPos bp = be.getBlockPos();
        Vec3 mouth = new Vec3(bp.getX() + 0.5, bp.getY() + 0.25, bp.getZ() + 0.5);
        Vec3 eye = victimEye(be, pt);
        if (eye == null) eye = mouth.add(0, 1.4, 0);
        Vec3 rel = eye.subtract(mouth);
        double dist = Math.max(1e-3, rel.length());
        Vec3 dir = rel.scale(1.0 / dist);
        Vec3 full = rel.subtract(dir.scale(Math.min(0.55, dist * 0.5)));   // stop just in front of the face
        p.offset = full.scale(reach).add(0, arc, 0);
        p.targetYaw = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
        p.pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp((float) dir.y, -1F, 1F))) * faceBlend;
        p.faceBlend = faceBlend;
    }

    private static Vec3 victimEye(CrocodileToyBlockEntity be, float pt) {
        Level level = be.getLevel();
        UUID id = be.getVictim();
        if (level != null && id != null) {
            Player pl = level.getPlayerByUUID(id);
            if (pl != null) return pl.getEyePosition(pt);
        }
        return be.getVictimPos();
    }

    private static float smooth(float x) { return x * x * (3F - 2F * x); }
    private static float ease(float x) { return 1F - (1F - x) * (1F - x); }
}
