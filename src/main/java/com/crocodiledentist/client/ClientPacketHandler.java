package com.crocodiledentist.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.UUID;

/** Client-only entry points for S2C packets (only ever referenced inside DistExecutor lambdas). */
public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void openScreen(BlockPos pos) {
        Minecraft.getInstance().setScreen(new CrocodileScreen(pos));
    }

    public static void blackout(UUID player, int ticks) {
        ClientBlackoutTracker.start(player, ticks);
    }
}
