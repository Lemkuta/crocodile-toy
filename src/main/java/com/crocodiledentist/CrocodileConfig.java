package com.crocodiledentist;

import net.minecraftforge.common.ForgeConfigSpec;

/** Common config (config/crocodiledentist-common.toml). Read on the server for gameplay values. */
public final class CrocodileConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue SOUND_VOLUME;
    public static final ForgeConfigSpec.IntValue BLACKOUT_SECONDS;
    public static final ForgeConfigSpec.BooleanValue VISUAL_LIGHTNING;
    public static final ForgeConfigSpec.DoubleValue MAX_PLAY_DISTANCE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("crocodile_dentist");
        SOUND_VOLUME = b.comment("Master volume multiplier for all toy sounds (0 = silent, 1 = normal, 2 = loud/far)")
                .defineInRange("soundVolume", 1.0, 0.0, 2.0);
        BLACKOUT_SECONDS = b.comment("How many seconds the bitten player stays black (visual only)")
                .defineInRange("blackoutSeconds", 10, 1, 120);
        VISUAL_LIGHTNING = b.comment("Spawn a harmless, visual-only lightning bolt on the bitten player")
                .define("visualLightning", true);
        MAX_PLAY_DISTANCE = b.comment("Max distance (blocks) from the toy at which presses are accepted by the server")
                .defineInRange("maxPlayDistance", 8.0, 3.0, 32.0);
        b.pop();
        SPEC = b.build();
    }

    private CrocodileConfig() {}
}
