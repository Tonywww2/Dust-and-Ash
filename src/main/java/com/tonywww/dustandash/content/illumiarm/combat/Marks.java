package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.IllumiarmDamage;
import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.content.illumiarm.part.Reaction;
import com.tonywww.dustandash.content.illumiarm.rules.MarkRules;
import com.tonywww.dustandash.content.illumiarm.rules.MarkRules.Outcome;
import com.tonywww.dustandash.platform.entity.DamageEvent;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.illumiarm.PlatformCombat;
import com.tonywww.dustandash.platform.level.PlatformLevels;
import com.tonywww.dustandash.platform.player.PlatformPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The marks that light leaves on whoever it hits, what they do, and how two of them react. Nothing of it is saved. */
public final class Marks {
    /** The reason for changed attributes. */
    private static final String REASON = "illumiarm_mark";
    private static final String HELD = "illumiarm_held";
    private static final int SECOND = 20;
    /** So often a mark can be seen on its bearer. */
    private static final int SHOW_EVERY = 5;
    /** Even many quick hits do not heal more often. */
    private static final int HEAL_EVERY = 10;
    private static final double GRAVITY = 0.08;
    private static final float BOSS_HELD = 0.5F;

    private static final Map<LivingEntity, Bearer> BEARERS = new IdentityHashMap<>();

    private Marks() {
    }

    /** Someone with a mark, or on whom one has left something. Times are ticks of the server. */
    private static final class Bearer {
        @Nullable
        private Mark mark;
        private double strength;
        @Nullable
        private UUID owner;
        private long until;
        private long nextReaction;
        private long nextBurn;
        private long nextHeal;
        private long lastAttack = Long.MIN_VALUE / 2;
        private double critical = 1;
        private long criticalUntil;
        private long heldUntil;

        private boolean isOver(long now) {
            return mark == null && now >= nextReaction && now >= criticalUntil && now >= heldUntil;
        }
    }

    private static long now(LivingEntity entity) {
        return ((ServerLevel) entity.level()).getServer().getTickCount();
    }

    /** A hit with an element, which leaves its mark or makes the one that is there react. */
    static void touch(Fighter fighter, LivingEntity target, String element, double strength) {
        Parts parts = Parts.of(target.level());
        Mark mark = parts.mark(element);
        if (mark == null) {
            return;
        }
        long now = now(target);
        Bearer bearer = BEARERS.computeIfAbsent(target, key -> new Bearer());
        Reaction reaction = bearer.mark == null ? null : parts.reaction(bearer.mark.id(), element);
        Outcome outcome = MarkRules.of(bearer.mark == null ? null : bearer.mark.id(), element, reaction != null, reaction != null && reaction.keeps(), now >= bearer.nextReaction);
        switch (outcome) {
            case MARKED -> put(fighter, target, mark, strength);
            case RENEWED -> put(fighter, target, mark, Math.max(strength, bearer.strength));
            case STRENGTHENED, USED_UP -> {
                bearer.nextReaction = now + reaction.cooldown();
                bearer.owner = fighter.player().getUUID();
                react(fighter, target, reaction);
                if (outcome == Outcome.USED_UP) {
                    bearer.mark = null;
                } else {
                    bearer.until = now + bearer.mark.lasts();
                }
                change(target, bearer, now);
            }
            case TOO_EARLY -> {
            }
        }
    }

    private static void react(Fighter fighter, LivingEntity target, Reaction reaction) {
        Moment moment = new Moment(Moment.Kind.REACTION, target, target.position(), 1, reaction.id());
        fighter.sound(IllumiarmSounds.REACTION, 0.8, 1);
        reaction.effects().forEach(effect -> IllumiarmApi.effect(effect.type()).run(fighter, moment, effect.options()));
        fighter.fire(moment);
        IllumiarmApi.tell(listener -> listener.reacted(fighter, target, reaction.id()));
        PlatformPlayers.award(fighter.player(), "illumiarm_reaction", "reaction");
    }

    /** Puts a mark on someone, whatever they had. */
    public static void put(IllumiarmApi.Wielder wielder, LivingEntity target, Mark mark, double strength) {
        long now = now(target);
        Bearer bearer = BEARERS.computeIfAbsent(target, key -> new Bearer());
        if (bearer.mark == null || !bearer.mark.id().equals(mark.id())) {
            bearer.nextBurn = now + SECOND;
        }
        bearer.mark = mark;
        bearer.strength = strength;
        bearer.owner = wielder.player().getUUID();
        bearer.until = now + mark.lasts();
        change(target, bearer, now);
    }

    /** The mark that someone has, or null. */
    @Nullable
    public static Mark of(LivingEntity target) {
        Bearer bearer = BEARERS.get(target);
        return bearer == null ? null : bearer.mark;
    }

    public static double strength(LivingEntity target) {
        Bearer bearer = BEARERS.get(target);
        return bearer == null || bearer.mark == null ? 0 : bearer.strength;
    }

    /** Makes the mark on someone stronger by {@code more}, but not above {@code most}. */
    public static void strengthen(LivingEntity target, double more, double most) {
        Bearer bearer = BEARERS.get(target);
        if (bearer != null && bearer.mark != null) {
            bearer.strength = Math.max(bearer.strength, Math.min(most, bearer.strength + more));
            change(target, bearer, now(target));
        }
    }

    /** The damage that a mark would still do by burning. */
    public static double burnLeft(LivingEntity target) {
        Bearer bearer = BEARERS.get(target);
        return bearer == null || bearer.mark == null ? 0
            : bearer.mark.burns() * bearer.strength * Math.ceil(Math.max(0, bearer.until - now(target)) / (double) SECOND);
    }

    /** The next hit on {@code target} within {@code ticks} does {@code times} its damage. */
    public static void promiseCritical(LivingEntity target, double times, int ticks) {
        Bearer bearer = BEARERS.computeIfAbsent(target, key -> new Bearer());
        bearer.critical = times;
        bearer.criticalUntil = now(target) + ticks;
    }

    static double takeCritical(LivingEntity target) {
        Bearer bearer = BEARERS.get(target);
        if (bearer == null || now(target) >= bearer.criticalUntil) {
            return 1;
        }
        bearer.criticalUntil = 0;
        return bearer.critical;
    }

    /** Someone cannot leave their place for so many ticks; a boss is only slowed down. */
    public static void hold(LivingEntity target, int ticks) {
        Bearer bearer = BEARERS.computeIfAbsent(target, key -> new Bearer());
        bearer.heldUntil = now(target) + ticks;
        change(target, bearer, now(target));
    }

    /** Makes the attributes of someone fit what is on them. */
    private static void change(LivingEntity target, Bearer bearer, long now) {
        Mark mark = bearer.mark;
        double strength = bearer.strength;
        PlatformCombat.armor(target, REASON, mark == null ? 1 : Math.max(0, 1 - mark.armor() * strength));
        PlatformCombat.weight(target, REASON, mark == null ? 1 : 1 + mark.weighs() * strength);
        PlatformEntities.slow(target, REASON, mark == null ? 1 : Math.max(0, 1 - mark.slows() * strength));
        PlatformEntities.slow(target, HELD, now >= bearer.heldUntil ? 1 : Hits.isBoss(target) ? BOSS_HELD : 0);
    }

    public static void tick(ServerLevel level) {
        if (BEARERS.isEmpty()) {
            return;
        }
        long now = level.getServer().getTickCount();
        for (LivingEntity entity : List.copyOf(BEARERS.keySet())) {
            Bearer bearer = BEARERS.get(entity);
            if (bearer == null || entity.level() != level) {
                continue;
            }
            if (entity.isRemoved() || !entity.isAlive()) {
                BEARERS.remove(entity);
                continue;
            }
            if (bearer.mark != null && now >= bearer.until) {
                bearer.mark = null;
            }
            change(entity, bearer, now);
            if (bearer.mark != null) {
                act(level, entity, bearer, bearer.mark, now);
            } else if (bearer.isOver(now)) {
                BEARERS.remove(entity);
            }
        }
    }

    private static void act(ServerLevel level, LivingEntity entity, Bearer bearer, Mark mark, long now) {
        if (now % SHOW_EVERY == 0) {
            show(level, entity, mark.color());
        }
        if (mark.weighs() > 0 && !entity.onGround() && !(entity instanceof Player)) {
            // What flies does not fall, however much it weighs.
            entity.setDeltaMovement(entity.getDeltaMovement().add(0, -GRAVITY * Math.min(1, mark.weighs() * bearer.strength), 0));
        }
        if (mark.burns() > 0 && now >= bearer.nextBurn) {
            bearer.nextBurn = now + SECOND;
            Player owner = bearer.owner == null ? null : level.getPlayerByUUID(bearer.owner);
            Vec3 speed = entity.getDeltaMovement();
            PlatformEntities.allowNextHit(entity);
            PlatformEntities.hurt(entity, IllumiarmDamage.of(level, owner, false), (float) (mark.burns() * bearer.strength
                * IllumiarmConfig.damageMultiplier() * (entity instanceof Player ? IllumiarmConfig.DAMAGE.players.get() : 1)));
            PlatformEntities.allowNextHit(entity);
            entity.setDeltaMovement(speed);
        }
    }

    private static void show(ServerLevel level, LivingEntity entity, int color) {
        level.sendParticles(PlatformLevels.dust((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 0.9F),
            entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 2, entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0);
    }

    /** Before armor: whoever is delayed cannot attack as often as they would. */
    public static void onAttack(DamageEvent event) {
        if (!(event.source().getEntity() instanceof LivingEntity attacker) || attacker == event.entity() || !(attacker.level() instanceof ServerLevel)) {
            return;
        }
        Bearer bearer = BEARERS.get(attacker);
        if (bearer != null && bearer.mark != null && bearer.mark.delays() > 0) {
            long now = now(attacker);
            // Everyone who is hit by the same attack.
            if (now == bearer.lastAttack) {
                return;
            }
            if (now - bearer.lastAttack < bearer.mark.delays() * bearer.strength) {
                event.cancel();
            } else {
                bearer.lastAttack = now;
            }
        }
    }

    /** After armor: a hit may give something back. */
    public static void onDamage(DamageEvent event) {
        Bearer bearer = BEARERS.get(event.entity());
        if (event.amount() > 0 && bearer != null && bearer.mark != null && bearer.mark.heals() > 0
                && event.source().getEntity() instanceof LivingEntity attacker && attacker != event.entity() && event.entity().level() instanceof ServerLevel) {
            long now = now(event.entity());
            if (now >= bearer.nextHeal) {
                bearer.nextHeal = now + HEAL_EVERY;
                attacker.heal((float) (bearer.mark.heals() * bearer.strength));
            }
        }
    }

    /** The world is gone. */
    public static void forget(ServerLevel level) {
        BEARERS.keySet().removeIf(entity -> entity.level() == level);
    }
}
