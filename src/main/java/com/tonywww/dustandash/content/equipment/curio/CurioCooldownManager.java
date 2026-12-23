package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Cooldowns of curio effects. They run in real time, so leaving the world does not stop them, and survive death. They are
 * kept in the player's persistent data and sent to the player's client for the overlay.
 */
public final class CurioCooldownManager {
    public static final String JUDGEMENT = ModInfo.MOD_ID + ":judgement";
    public static final String LIGHT_FORGED_HALO = ModInfo.MOD_ID + ":light_forged_halo";
    public static final String VOID_RING = ModInfo.MOD_ID + ":void_ring";

    private static final String COOLDOWNS_KEY = ModInfo.MOD_ID + ":curio_cooldowns";
    private static final String ENDS_AT_KEY = "EndsAtEpochMillis";
    private static final String DURATION_KEY = "DurationTicks";
    private static final long MILLIS_PER_TICK = 50L;

    private CurioCooldownManager() {
    }

    /** A running cooldown as the client shows it. */
    public record CooldownSnapshot(String id, int remainingTicks, int durationTicks) {
    }

    public static boolean isOnCooldown(Player player, String cooldownId) {
        CompoundTag cooldowns = getCooldowns(player);
        if (!PlatformNbt.hasCompound(cooldowns, cooldownId)) {
            return false;
        }
        CompoundTag cooldown = PlatformNbt.getCompound(cooldowns, cooldownId);
        if (PlatformNbt.getLong(cooldown, ENDS_AT_KEY) <= System.currentTimeMillis()) {
            cooldowns.remove(cooldownId);
            saveCooldowns(player, cooldowns);
            return false;
        }
        return true;
    }

    /** Starts a cooldown over; a duration of 0 ends it. */
    public static void start(ServerPlayer player, String cooldownId, int durationTicks) {
        CompoundTag cooldowns = getCooldowns(player);
        if (durationTicks <= 0) {
            cooldowns.remove(cooldownId);
        } else {
            CompoundTag cooldown = new CompoundTag();
            cooldown.putInt(DURATION_KEY, durationTicks);
            cooldown.putLong(ENDS_AT_KEY, saturatedAdd(System.currentTimeMillis(), (long) durationTicks * MILLIS_PER_TICK));
            cooldowns.put(cooldownId, cooldown);
        }
        saveCooldowns(player, cooldowns);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        CurioCooldownSyncPacket.send(player, snapshots(player));
    }

    /** Takes the cooldowns over to the new player object after death. */
    public static void copyState(Player original, Player clone) {
        CompoundTag originalData = original.getPersistentData();
        if (PlatformNbt.hasCompound(originalData, COOLDOWNS_KEY)) {
            clone.getPersistentData().put(COOLDOWNS_KEY, PlatformNbt.getCompound(originalData, COOLDOWNS_KEY).copy());
        }
    }

    /** The running cooldowns; ended and unreadable ones are removed on the way. */
    private static List<CooldownSnapshot> snapshots(Player player) {
        CompoundTag cooldowns = getCooldowns(player);
        long now = System.currentTimeMillis();
        List<CooldownSnapshot> snapshots = new ArrayList<>();
        boolean changed = false;
        for (String key : PlatformNbt.keys(cooldowns)) {
            CompoundTag cooldown = PlatformNbt.getCompound(cooldowns, key);
            long remainingMillis = PlatformNbt.getLong(cooldown, ENDS_AT_KEY) - now;
            int durationTicks = PlatformNbt.getInt(cooldown, DURATION_KEY);
            if (PlatformIdentifier.tryParse(key) == null || remainingMillis <= 0L || durationTicks <= 0) {
                cooldowns.remove(key);
                changed = true;
                continue;
            }
            long remainingTicks = Math.max(1L, (remainingMillis + MILLIS_PER_TICK - 1L) / MILLIS_PER_TICK);
            snapshots.add(new CooldownSnapshot(key, (int) Math.min(Integer.MAX_VALUE, remainingTicks), durationTicks));
        }
        if (changed) {
            saveCooldowns(player, cooldowns);
        }
        return snapshots;
    }

    private static CompoundTag getCooldowns(Player player) {
        return PlatformNbt.getCompound(player.getPersistentData(), COOLDOWNS_KEY);
    }

    private static void saveCooldowns(Player player, CompoundTag cooldowns) {
        player.getPersistentData().put(COOLDOWNS_KEY, cooldowns);
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0L && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
