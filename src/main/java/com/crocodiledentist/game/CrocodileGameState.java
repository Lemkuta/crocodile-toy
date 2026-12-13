package com.crocodiledentist.game;

/** Game state machine: READY -> PLAYING -> BITING -> RETURNING -> RESETTING -> READY. */
public enum CrocodileGameState {
    READY, PLAYING, BITING, RETURNING, RESETTING;

    /** True while an animation runs and teeth can't be pressed. */
    public boolean isLocked() {
        return this == BITING || this == RETURNING || this == RESETTING;
    }

    public boolean acceptsPresses() {
        return this == READY || this == PLAYING;
    }

    public static CrocodileGameState byOrdinal(int i) {
        CrocodileGameState[] v = values();
        return i >= 0 && i < v.length ? v[i] : READY;
    }
}
