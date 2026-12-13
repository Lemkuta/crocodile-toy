package com.crocodiledentist.client;

import net.minecraft.Util;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Which players are currently rendered black on this client (wall-clock based, self-expiring). */
public final class ClientBlackoutTracker {
    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    private ClientBlackoutTracker() {}

    public static void start(UUID id, int ticks) {
        UNTIL.put(id, Util.getMillis() + ticks * 50L);
    }

    public static boolean isBlack(UUID id) {
        Long end = UNTIL.get(id);
        if (end == null) return false;
        if (Util.getMillis() >= end) {
            UNTIL.remove(id);
            return false;
        }
        return true;
    }

    /** Drop stale entries (called on logout and occasionally) so the map can never leak. */
    public static void clear() {
        UNTIL.clear();
    }

    public static void prune() {
        long now = Util.getMillis();
        Iterator<Map.Entry<UUID, Long>> it = UNTIL.entrySet().iterator();
        while (it.hasNext()) if (it.next().getValue() <= now) it.remove();
    }
}
