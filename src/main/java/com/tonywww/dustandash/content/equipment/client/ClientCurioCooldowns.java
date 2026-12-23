package com.tonywww.dustandash.content.equipment.client;

import com.tonywww.dustandash.content.equipment.curio.CurioCooldownManager.CooldownSnapshot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The running curio cooldowns the server sent, by cooldown id. */
final class ClientCurioCooldowns {
    private static final long MILLIS_PER_TICK = 50L;
    private static final Map<String, ActiveCooldown> ACTIVE = new LinkedHashMap<>();

    private ClientCurioCooldowns() {
    }

    static void replace(List<CooldownSnapshot> snapshots) {
        long now = System.currentTimeMillis();
        ACTIVE.clear();
        for (CooldownSnapshot snapshot : snapshots) {
            if (snapshot.remainingTicks() > 0 && snapshot.durationTicks() > 0) {
                ACTIVE.put(snapshot.id(), new ActiveCooldown(now + (long) snapshot.remainingTicks() * MILLIS_PER_TICK, snapshot.durationTicks()));
            }
        }
    }

    static Map<String, ActiveCooldown> active() {
        long now = System.currentTimeMillis();
        ACTIVE.entrySet().removeIf(entry -> entry.getValue().endsAtEpochMillis() <= now);
        return Map.copyOf(ACTIVE);
    }

    static void clear() {
        ACTIVE.clear();
    }

    record ActiveCooldown(long endsAtEpochMillis, int durationTicks) {
        /** The part that is left, from 1 at the start to 0. */
        float progress(long now) {
            long durationMillis = (long) durationTicks * MILLIS_PER_TICK;
            if (durationMillis <= 0L) {
                return 0F;
            }
            return Math.max(0F, Math.min(1F, (float) (endsAtEpochMillis - now) / (float) durationMillis));
        }
    }
}
