package com.crocodiledentist.game;

import net.minecraft.util.RandomSource;

/** Picks the dangerous tooth. Only ever called on the logical server. */
public final class CrocodileRandomizer {
    private CrocodileRandomizer() {}

    public static int pickDangerousTooth(RandomSource random) {
        return random.nextInt(CrocodileToothHitbox.COUNT);
    }
}
