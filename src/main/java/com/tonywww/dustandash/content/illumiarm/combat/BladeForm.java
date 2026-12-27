package com.tonywww.dustandash.content.illumiarm.combat;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi.Action;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mirror;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.illumiarm.PlatformCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A blade of light: a series of swings, a thrust that takes the player along, and a bloom of circles around them. */
public final class BladeForm implements Action {
    /** Degrees from one blade to the next. */
    private static final double SIDE = 60;
    /** Speed for each block of the thrust, and up from the ground, which would brake it. */
    private static final double THRUST = 0.32;
    private static final double LIFT = 0.12;
    private static final double MOST_THRUST = 2.5;
    private static final int SWING_SHOWS = 6;
    private static final int THRUST_SHOWS = 8;

    @Override
    public void attack(Wielder wielder, JsonObject json, int step) {
        Form.Attack attack = Form.of(json).attack();
        Mirror.Melee mirror = Mirror.of(wielder.mirror()).melee();
        int last = attack.damage().size() - 1;
        double damage = attack.damage().get(step % attack.damage().size()) * (step == last ? 1 + mirror.heavy() : 1);
        double reach = attack.reach() + mirror.reach();
        Map<LivingEntity, List<Double>> targets = new LinkedHashMap<>();
        swing(wielder, targets, 0, reach, attack, mirror, damage);
        for (int side = 1; side <= mirror.sideBlades(); side++) {
            swing(wielder, targets, side * SIDE, reach, attack, mirror, damage * mirror.sideDamage());
            swing(wielder, targets, -side * SIDE, reach, attack, mirror, damage * mirror.sideDamage());
        }
        PlatformCombat.swing(wielder.player());
        SlashEntity.show(wielder, step == last ? SlashEntity.Kind.LAST : step % 2 == 0 ? SlashEntity.Kind.RIGHT : SlashEntity.Kind.LEFT,
            reach, mirror.sideBlades(), SWING_SHOWS);
        PierceForm.sound(wielder, IllumiarmSounds.SWING, 0.7F, step == last ? 0.8F : 1F + step * 0.08F);
        wielder.strike(Blow.ATTACK, targets);
    }

    private static void swing(Wielder wielder, Map<LivingEntity, List<Double>> targets, double turn, double reach, Form.Attack attack, Mirror.Melee mirror, double damage) {
        LightPath.cone(wielder.player(), turn, reach, attack.width()).keySet().stream().limit(mirror.single() ? 1 : attack.targets())
            .forEach(target -> targets.computeIfAbsent(target, key -> new ArrayList<>()).add(damage));
    }

    @Override
    public void skill(Wielder wielder, JsonObject json, double charge) {
        Form.Skill skill = Form.of(json).skill();
        Mirror.Melee mirror = Mirror.of(wielder.mirror()).melee();
        ServerPlayer player = wielder.player();
        Vec3 look = player.getViewVector(1);
        double reach = skill.reach() + mirror.reach();
        LightPath.Shot shot = new LightPath.Shot(1, 0, reach, skill.width(), mirror.single() ? 1 : skill.targets());
        Map<LivingEntity, List<Double>> targets = new LinkedHashMap<>();
        LightPath.beams(player, player.getEyePosition(), look, shot).get(0).targets().forEach(target -> targets.put(target, List.of(skill.damage())));
        Vec3 ahead = look.scale(Math.min(MOST_THRUST, reach * THRUST));
        player.setDeltaMovement(ahead.x(), ahead.y() * 0.5 + (player.onGround() ? LIFT : 0), ahead.z());
        PlatformEntities.tellSpeed(player);
        PlatformCombat.swing(player);
        SlashEntity.show(wielder, SlashEntity.Kind.THRUST, reach, 0, THRUST_SHOWS);
        PierceForm.sound(wielder, IllumiarmSounds.SKILL, 0.8F, 1.25F);
        wielder.strike(Blow.SKILL, targets);
    }

    @Override
    public void bloom(Wielder wielder, JsonObject json, int tick) {
        Form.Bloom bloom = Form.of(json).bloom();
        if (tick % bloom.interval() != 0) {
            return;
        }
        ServerPlayer player = wielder.player();
        double reach = bloom.reach() + Mirror.of(wielder.mirror()).melee().reach();
        Map<LivingEntity, List<Double>> targets = new LinkedHashMap<>();
        LightPath.around(player, player.position().add(0, player.getBbHeight() / 2, 0), reach).forEach(target -> targets.put(target, List.of(bloom.damage())));
        PlatformCombat.swing(player);
        SlashEntity.show(wielder, SlashEntity.Kind.CIRCLE, reach, 0, bloom.interval());
        PierceForm.sound(wielder, IllumiarmSounds.SWING, 0.9F, 0.7F + tick * 0.01F);
        wielder.strike(Blow.BLOOM, targets);
    }
}
