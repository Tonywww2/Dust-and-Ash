package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.platform.entity.DamageEvent;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Everybody who fights with an Illumiarm, on the server. Nothing of it is saved: whoever comes back begins without light. */
public final class Combat {
    private static final Map<UUID, Fighter> FIGHTERS = new HashMap<>();

    private Combat() {
    }

    /** The player as someone who fights, or null without an Illumiarm in the main hand. */
    @Nullable
    static Fighter fighter(ServerPlayer player) {
        Fighter fighter = FIGHTERS.get(player.getUUID());
        if (fighter == null) {
            fighter = new Fighter(player);
            if (!fighter.look()) {
                return null;
            }
            FIGHTERS.put(player.getUUID(), fighter);
            return fighter;
        }
        fighter.become(player);
        return fighter.look() ? fighter : null;
    }

    @Nullable
    public static Wielder wielder(ServerPlayer player) {
        return fighter(player);
    }

    public static void tick(ServerPlayer player) {
        Fighter fighter = fighter(player);
        if (fighter == null) {
            fighter = FIGHTERS.get(player.getUUID());
        }
        if (fighter != null) {
            fighter.tick();
        }
    }

    /** The use key. It counts until {@link InputPacket.Kind#SKILL_UP}. */
    public static void pressSkill(ServerPlayer player) {
        Fighter fighter = fighter(player);
        if (fighter != null) {
            fighter.pressSkill();
        }
    }

    /** What the client says about the keys. */
    public static void input(ServerPlayer player, InputPacket.Kind kind) {
        Fighter fighter = fighter(player);
        if (fighter == null || player.isSpectator() || !player.isAlive()) {
            return;
        }
        switch (kind) {
            case ATTACK_DOWN -> fighter.pressAttack();
            case ATTACK_UP -> fighter.releaseAttack();
            case SKILL_UP -> fighter.releaseSkill();
            case SWITCH -> fighter.switchForm();
            case BLOOM -> fighter.startBloom();
        }
    }

    public static void leave(ServerPlayer player) {
        FIGHTERS.remove(player.getUUID());
    }

    public static void respawn(ServerPlayer player) {
        Fighter fighter = FIGHTERS.get(player.getUUID());
        if (fighter != null && player.isAlive()) {
            fighter.become(player);
            fighter.comeBack();
        }
    }

    /** After armor: too much light makes the player suffer more, and disturbs what takes time. */
    public static void onDamage(DamageEvent event) {
        Fighter fighter = event.entity() instanceof ServerPlayer player ? FIGHTERS.get(player.getUUID()) : null;
        if (fighter != null) {
            event.setAmount((float) (event.amount() * fighter.suffer(event.amount())));
        }
    }
}
