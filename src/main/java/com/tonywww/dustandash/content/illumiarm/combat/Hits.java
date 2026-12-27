package com.tonywww.dustandash.content.illumiarm.combat;

import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.IllumiarmDamage;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.rules.HitRules;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/** Whom an Illumiarm can hit, and what a hit comes to. */
public final class Hits {
    /** They cannot be held in a place, and a bloom takes only a part of them. */
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, PlatformIdentifier.id("illumiarm_bosses"));
    /** How much of the push that comes with a hit is left; a beam that hits twice a second would send everyone away. */
    private static final double MELEE_PUSH = 0.5;

    private Hits() {
    }

    public static boolean isBoss(LivingEntity entity) {
        return entity.getType().builtInRegistryHolder().is(BOSSES);
    }

    /** The one whom a hit on {@code entity} hurts, or null if the player cannot, or should not, hurt them. */
    @Nullable
    public static LivingEntity target(Player player, Entity entity) {
        if (!(PlatformEntities.parent(entity) instanceof LivingEntity target) || target == player || target.level() != player.level() || !target.isAlive() || target.isSpectator()
                || !target.isAttackable() || !player.canAttack(target) || isFriend(player, target)
                || target instanceof Player other && !player.canHarmPlayer(other)) {
            return null;
        }
        return target;
    }

    /** Whoever is in the same team, and what belongs to the player. */
    public static boolean isFriend(Player player, LivingEntity other) {
        return player.isAlliedTo(other) || other instanceof OwnableEntity pet && pet.getOwner() == player;
    }

    /** See {@code IllumiarmApi.Wielder}. */
    static int strike(Fighter fighter, Blow blow, Map<LivingEntity, ? extends Collection<Double>> targets) {
        IllumiarmConfig.DamageOptions options = IllumiarmConfig.DAMAGE;
        Map<LivingEntity, Double> hits = new LinkedHashMap<>();
        targets.forEach((target, beams) -> {
            if (target(fighter.player(), target) == target) {
                hits.put(target, HitRules.merged(beams, options.sideBeams.get()));
            }
        });
        double part = HitRules.groupPart(hits.values(), options.group.get() / shareOfBeam(fighter)) * (blow == Blow.SKILL ? fighter.skillFactor() : 1);
        LivingEntity first = null;
        int count = 0;
        for (Map.Entry<LivingEntity, Double> hit : hits.entrySet()) {
            LivingEntity target = hit.getKey();
            if (hurt(fighter, blow, target, hit.getValue() * part, false)) {
                first = first == null ? target : first;
                count++;
            }
        }
        if (first != null && blow != Blow.EFFECT) {
            fighter.hit(blow, first);
        }
        return count;
    }

    /** What one of several beams does of what a whole one does: the limit for groups counts whole ones. */
    private static double shareOfBeam(Fighter fighter) {
        Form form = fighter.parts().form();
        double share = form == null || form.melee() ? 1 : fighter.parts().mirror().ranged().damage();
        return share <= 0 ? 1 : Math.min(1, share);
    }

    static boolean strike(Fighter fighter, LivingEntity target, double factor, boolean ignoresArmor) {
        return target(fighter.player(), target) == target && hurt(fighter, Blow.EFFECT, target, factor, ignoresArmor);
    }

    private static boolean hurt(Fighter fighter, Blow blow, LivingEntity target, double factor, boolean ignoresArmor) {
        double amount = factor * fighter.damage() * (target instanceof Player ? IllumiarmConfig.DAMAGE.players.get() : 1) * Marks.takeCritical(target);
        if (blow == Blow.BLOOM && isBoss(target)) {
            amount = fighter.leftOfBloom(target, amount);
        }
        if (amount <= 0) {
            return false;
        }
        // Attacks keep to the time that anyone is safe after a hit, everything else is paid for.
        if (blow != Blow.ATTACK) {
            PlatformEntities.allowNextHit(target);
        }
        Vec3 speed = target.getDeltaMovement();
        if (!PlatformEntities.hurt(target, IllumiarmDamage.of(fighter.level(), fighter.player(), ignoresArmor), (float) amount)) {
            return false;
        }
        boolean melee = blow != Blow.EFFECT && fighter.parts().form() != null && fighter.parts().form().melee();
        target.setDeltaMovement(speed.lerp(target.getDeltaMovement(), melee ? MELEE_PUSH : 0));
        float done = (float) amount;
        IllumiarmApi.tell(listener -> listener.hit(fighter, target, blow, done));
        Core core = fighter.parts().core();
        if (!target.isAlive()) {
            fighter.fire(new Moment(Moment.Kind.KILL, target, target.position(), 1, ""));
        } else if (core != null && blow != Blow.EFFECT) {
            Marks.touch(fighter, target, blow == Blow.ATTACK ? core.attack() : core.skill(), core.strength());
        }
        return true;
    }
}
