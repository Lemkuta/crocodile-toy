package com.crocodiledentist.block;

import com.crocodiledentist.CrocodileDentistMod;
import com.crocodiledentist.game.CrocodileGameManager;
import com.crocodiledentist.game.CrocodileGameState;
import com.crocodiledentist.game.CrocodileRandomizer;
import com.crocodiledentist.game.CrocodileToothHitbox;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Holds the whole game state of one toy. The server is authoritative; clients receive a synced copy.
 * The dangerous tooth is NOT sent to clients until a bite is under way, so nobody can peek.
 */
public class CrocodileToyBlockEntity extends BlockEntity {
    private static final int VIEWER_TIMEOUT_TICKS = 100;

    private CrocodileGameState state = CrocodileGameState.READY;
    private int pressedMask = 0;
    private int dangerTooth = -1;
    private long stateStart = 0;
    @Nullable private UUID victim;
    @Nullable private Vec3 victimPos;

    /** Server only: players with the GUI open -> last heartbeat game time. */
    private final Map<UUID, Long> viewers = new HashMap<>();

    // ---- client-only animation data (plain arrays, harmless on the server)
    public final float[] toothPress = new float[CrocodileToothHitbox.COUNT];
    private final float[] toothVel = new float[CrocodileToothHitbox.COUNT];
    private long lastAnimMillis = 0;

    public CrocodileToyBlockEntity(BlockPos pos, BlockState blockState) {
        super(CrocodileDentistMod.CROCODILE_TOY_BE.get(), pos, blockState);
    }

    // ------------------------------------------------------------------ ticking
    public static void serverTick(Level level, BlockPos pos, BlockState st, CrocodileToyBlockEntity be) {
        if (level instanceof ServerLevel sl) CrocodileGameManager.serverTick(sl, be);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) {
            if (state.isLocked()) { // world was saved mid-animation: restart cleanly from RESETTING
                state = CrocodileGameState.RESETTING;
                stateStart = level.getGameTime();
            }
            if (dangerTooth < 0) dangerTooth = CrocodileRandomizer.pickDangerousTooth(level.getRandom());
            setChanged();
        }
    }

    // ------------------------------------------------------------------ server mutations
    public void press(int tooth) {
        pressedMask |= 1 << tooth;
        sync();
    }

    public void clearPressed(int tooth) {
        pressedMask &= ~(1 << tooth);
        sync();
    }

    public void startBite(UUID who, Vec3 eyePos, long now) {
        victim = who;
        victimPos = eyePos;
        state = CrocodileGameState.BITING;
        stateStart = now;
        sync();
    }

    public void setStateIfDifferent(CrocodileGameState s, long now) {
        if (state != s) {
            state = s;
            stateStart = now;
            sync();
        }
    }

    /** End of RESETTING: clean slate, new dangerous tooth, back to READY. */
    public void finishReset(ServerLevel sl) {
        pressedMask = 0;
        victim = null;
        victimPos = null;
        dangerTooth = CrocodileRandomizer.pickDangerousTooth(sl.getRandom());
        state = CrocodileGameState.READY;
        stateStart = sl.getGameTime();
        sync();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState bs = getBlockState();
            level.sendBlockUpdated(worldPosition, bs, bs, Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------ viewers (server)
    public void addViewer(UUID id, long now) { viewers.put(id, now); }
    public void removeViewer(UUID id) { viewers.remove(id); }

    public void pruneViewers(ServerLevel sl, long now) {
        if (viewers.isEmpty()) return;
        Iterator<Map.Entry<UUID, Long>> it = viewers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(e.getKey());
            if (p == null || p.level() != sl || now - e.getValue() > VIEWER_TIMEOUT_TICKS
                    || p.distanceToSqr(Vec3.atCenterOf(worldPosition)) > 48 * 48) {
                it.remove();
            }
        }
    }

    public boolean hasViewers() { return !viewers.isEmpty(); }

    /** Server-side rule: not while animating and not while somebody has the GUI open. */
    public boolean canBeBroken() {
        return !state.isLocked() && viewers.isEmpty();
    }

    // ------------------------------------------------------------------ getters
    public CrocodileGameState getState() { return state; }
    public boolean isPressed(int i) { return (pressedMask & (1 << i)) != 0; }
    public int getPressedMask() { return pressedMask; }
    public int getPressedCount() { return Integer.bitCount(pressedMask); }
    public int getDangerTooth() { return dangerTooth; }
    public long getStateStart() { return stateStart; }
    @Nullable public UUID getVictim() { return victim; }
    @Nullable public Vec3 getVictimPos() { return victimPos; }

    // ------------------------------------------------------------------ client tooth spring animation
    public void updateToothAnim() {
        long nowMs = Util.getMillis();
        float dt = lastAnimMillis == 0 ? 0F : Math.min(0.05F, (nowMs - lastAnimMillis) / 1000F);
        lastAnimMillis = nowMs;
        if (dt <= 0F) return;
        for (int i = 0; i < toothPress.length; i++) {
            float target = isPressed(i) ? 1F : 0F;
            float acc = 520F * (target - toothPress[i]) - 22F * toothVel[i];
            toothVel[i] += acc * dt;
            toothPress[i] += toothVel[i] * dt;
        }
    }

    // ------------------------------------------------------------------ persistence + sync
    private void writeData(CompoundTag tag, boolean full) {
        tag.putInt("State", state.ordinal());
        tag.putInt("Pressed", pressedMask);
        tag.putLong("Start", stateStart);
        if (victim != null) tag.putUUID("Victim", victim);
        if (victimPos != null) {
            tag.putDouble("VX", victimPos.x);
            tag.putDouble("VY", victimPos.y);
            tag.putDouble("VZ", victimPos.z);
        }
        if (full || state.isLocked()) tag.putInt("Danger", dangerTooth);
    }

    private void readData(CompoundTag tag) {
        state = CrocodileGameState.byOrdinal(tag.getInt("State"));
        pressedMask = tag.getInt("Pressed") & ((1 << CrocodileToothHitbox.COUNT) - 1);
        stateStart = tag.getLong("Start");
        victim = tag.hasUUID("Victim") ? tag.getUUID("Victim") : null;
        victimPos = tag.contains("VX") ? new Vec3(tag.getDouble("VX"), tag.getDouble("VY"), tag.getDouble("VZ")) : null;
        dangerTooth = tag.contains("Danger") ? tag.getInt("Danger") : -1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeData(tag, true);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readData(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        writeData(tag, false);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(10.0); // the croc may leap far from its block
    }
}
