package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.rules.BossFight;
import com.tonywww.dustandash.content.boss.rules.BossFight.Damage;
import com.tonywww.dustandash.content.boss.rules.BossMoves;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Plan;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Spot;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What one boss does to the players: its blows, the ground that takes longer to cross, and the way through the edge of the arena. */
final class BossBlows {
    private static final ResourceKey<DamageType> AVATAR = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "avatar_of_azathoth");
    private static final ResourceKey<DamageType> NULLIFICATION = PlatformIdentifier.key(Registries.DAMAGE_TYPE, "nullification");
    private static final double PUSH = 0.45;
    private static final double THROW = 0.7;
    /** Whoever is struck in the air goes down at this speed and cannot fly for this many ticks. */
    private static final double FALL = -0.55;
    private static final int FALL_TICKS = 10;
    /** Walking speed only changes by this much at once, so that it is not sent all the time. */
    private static final double STEPS = 20;

    /** Someone who was struck out of the air. */
    private static final class Fall {
        private int ticks = FALL_TICKS;
        private boolean flew;
    }

    private final BossEntity boss;
    private final Map<ServerPlayer, Fall> falling = new HashMap<>();
    private final Set<ServerPlayer> slowed = new HashSet<>();

    BossBlows(BossEntity boss) {
        this.boss = boss;
    }

    /** @param source where the blow comes from, in the arena around {@code middle} */
    void strike(ServerPlayer player, Vec3 middle, Plan plan, Spot source, Damage damage) {
        Vec3 from = middle.add(source.x(), player.getY() - middle.y() + 1, source.z());
        Vec3 speed = player.getDeltaMovement();
        // Being hurt by something else a moment ago is no protection.
        PlatformEntities.allowNextHit(player);
        float amount = (float) damage.amount(boss.getAttributeValue(Attributes.ATTACK_DAMAGE));
        boolean toNothing = plan.move() == Move.NULLIFY;
        // Whoever dies of it is said to have become what its body is at that moment.
        DamageSource blow = PlatformEntities.damage(boss.level(), toNothing ? NULLIFICATION : AVATAR, boss, from,
            toNothing ? "death.attack.nullification" : "death.attack.avatar_of_azathoth." + plan.start().phase());
        if (!PlatformEntities.hurt(player, blow, amount)) {
            return;
        }
        player.setDeltaMovement(speed);
        PlatformEntities.push(player, PUSH, from, blow, amount);
        if (plan.isHigh() && !player.onGround() && player.getY() - middle.y() > BossMoves.AIR) {
            falling.put(player, new Fall());
            player.setDeltaMovement(player.getDeltaMovement().x(), FALL, player.getDeltaMovement().z());
        }
    }

    /** Its body takes a swing, and whoever stands on it is thrown off, away from its foot. */
    void shakeOff(ServerPlayer player, Vec3 foot) {
        Vec3 out = player.position().subtract(foot).multiply(1, 0, 1).normalize();
        player.setDeltaMovement(out.x() * THROW, THROW, out.z() * THROW);
        PlatformEntities.tellSpeed(player);
    }

    /** The ring of blocks that closes before the boss comes takes someone along, towards the middle. */
    static void sweep(RiteEntity rite, ServerPlayer player) {
        Vec3 out = player.position().subtract(rite.position()).multiply(1, 0, 1).normalize();
        Vec3 from = player.position().add(out);
        float amount = (float) BossConfig.FIGHT.ringDamage().amount(BossConfig.FIGHT.attackDamage.get());
        DamageSource blow = PlatformEntities.damage(rite.level(), AVATAR, rite, from, "death.attack.avatar_of_azathoth.0");
        if (PlatformEntities.hurt(player, blow, amount)) {
            PlatformEntities.push(player, PUSH, from, blow, amount);
        }
    }

    void tick(List<ServerPlayer> players, Vec3 middle, BossFight fight) {
        falling.entrySet().removeIf(entry -> hasFallen(entry.getKey(), entry.getValue()));
        for (ServerPlayer player : players) {
            double x = player.getX() - middle.x();
            double z = player.getZ() - middle.z();
            boolean up = player.getY() - middle.y() > BossMoves.AIR;
            slow(player, up ? 1 : Math.round(fight.strideAt(x, z) * STEPS) / STEPS);
            Spot out = BossMoves.passage(fight.plan(), fight.beat(), x, z);
            if (out != null) {
                PlatformPlayers.move(player, new Vec3(middle.x() + out.x(), player.getY(), middle.z() + out.z()));
            }
        }
        List.copyOf(slowed).stream().filter(player -> !players.contains(player)).forEach(player -> slow(player, 1));
    }

    /** Whether it is over. Then they may fly on. */
    private static boolean hasFallen(ServerPlayer player, Fall fall) {
        if (player.getAbilities().flying) {
            fall.flew = true;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (--fall.ticks > 0 && player.isAlive()) {
            return false;
        }
        if (fall.flew && player.getAbilities().mayfly && !player.onGround()) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        return true;
    }

    private void slow(ServerPlayer player, double part) {
        PlatformEntities.slow(player, "deep_ground", part);
        if (part == 1) {
            slowed.remove(player);
        } else {
            slowed.add(player);
        }
    }

    /** Nobody is held any longer. */
    void release() {
        falling.forEach((player, fall) -> {
            fall.ticks = 1;
            hasFallen(player, fall);
        });
        falling.clear();
        List.copyOf(slowed).forEach(player -> slow(player, 1));
    }
}
