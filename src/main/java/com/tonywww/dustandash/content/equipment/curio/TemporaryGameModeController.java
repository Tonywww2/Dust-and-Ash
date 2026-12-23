package com.tonywww.dustandash.content.equipment.curio;

import com.tonywww.dustandash.content.equipment.ImbaRules;
import com.tonywww.dustandash.core.ModInfo;
import com.tonywww.dustandash.platform.data.PlatformNbt;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/**
 * The spectator time after a rescue by the Void Ring. It runs in real time and is kept in the player's persistent data, so
 * it ends even if the player dies, changes the dimension or leaves in between.
 */
public final class TemporaryGameModeController {
    private static final String STATE_KEY = ModInfo.MOD_ID + ":temporary_game_mode";
    private static final String ORIGINAL_MODE_KEY = "OriginalMode";
    private static final String ENDS_AT_KEY = "EndsAtEpochMillis";
    private static final String GRANT_RESISTANCE_KEY = "GrantResistanceOnReturn";
    private static final long MILLIS_PER_TICK = 50L;

    private TemporaryGameModeController() {
    }

    public static void enterSpectator(ServerPlayer player, int durationTicks, boolean grantResistanceOnReturn) {
        if (durationTicks <= 0) {
            if (grantResistanceOnReturn) {
                grantResistance(player);
            }
            return;
        }
        CompoundTag playerData = player.getPersistentData();
        CompoundTag state;
        if (PlatformNbt.hasCompound(playerData, STATE_KEY)) {
            state = PlatformNbt.getCompound(playerData, STATE_KEY);
        } else {
            state = new CompoundTag();
            state.putInt(ORIGINAL_MODE_KEY, player.gameMode.getGameModeForPlayer().getId());
        }
        state.putLong(ENDS_AT_KEY, saturatedAdd(System.currentTimeMillis(), (long) durationTicks * MILLIS_PER_TICK));
        if (grantResistanceOnReturn) {
            state.putBoolean(GRANT_RESISTANCE_KEY, true);
        }
        playerData.put(STATE_KEY, state);
        enforceSpectator(player);
    }

    /** Ends the time when it is over, otherwise keeps the player a spectator. */
    public static void reconcile(ServerPlayer player) {
        CompoundTag playerData = player.getPersistentData();
        if (!PlatformNbt.hasCompound(playerData, STATE_KEY)) {
            return;
        }
        CompoundTag state = PlatformNbt.getCompound(playerData, STATE_KEY);
        if (System.currentTimeMillis() < PlatformNbt.getLong(state, ENDS_AT_KEY)) {
            enforceSpectator(player);
            return;
        }
        GameType originalMode = GameType.byId(PlatformNbt.getInt(state, ORIGINAL_MODE_KEY));
        boolean grantResistance = PlatformNbt.getBoolean(state, GRANT_RESISTANCE_KEY);
        playerData.remove(STATE_KEY);
        if (player.gameMode.getGameModeForPlayer() != originalMode) {
            player.setGameMode(originalMode);
        }
        if (grantResistance) {
            grantResistance(player);
        }
    }

    /** While the time runs nothing else may take the player out of spectator mode. */
    public static boolean allowsGameMode(ServerPlayer player, GameType mode) {
        return mode == GameType.SPECTATOR || !PlatformNbt.hasCompound(player.getPersistentData(), STATE_KEY);
    }

    public static void copyState(Player original, Player clone) {
        CompoundTag originalData = original.getPersistentData();
        if (PlatformNbt.hasCompound(originalData, STATE_KEY)) {
            clone.getPersistentData().put(STATE_KEY, PlatformNbt.getCompound(originalData, STATE_KEY).copy());
        }
    }

    private static void enforceSpectator(ServerPlayer player) {
        if (player.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            player.setGameMode(GameType.SPECTATOR);
        }
    }

    private static void grantResistance(ServerPlayer player) {
        player.addEffect(StatusEffect.RESISTANCE.of(ImbaRules.voidRingResistanceDurationTicks(), ImbaRules.voidRingResistanceAmplifier()));
    }

    private static long saturatedAdd(long left, long right) {
        if (right > 0L && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }
}
