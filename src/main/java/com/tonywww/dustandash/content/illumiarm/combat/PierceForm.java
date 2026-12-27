package com.tonywww.dustandash.content.illumiarm.combat;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi.Action;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mirror;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Shoots beams of light: one that stays as long as the attacks go on, one that goes through everybody, and a pillar for a bloom. */
public final class PierceForm implements Action {
    private static final int EVERYBODY = 100;
    private static final int SKILL_SHOWS = 12;

    @Override
    public void attack(Wielder wielder, JsonObject json, int step) {
        Form form = Form.of(json);
        Form.Attack attack = form.attack();
        Mirror.Ranged mirror = Mirror.of(wielder.mirror()).ranged();
        LightPath.Shot shot = shot(mirror, attack.reach(), attack.width(), attack.targets());
        int shows = (int) Math.ceil(attack.interval() * mirror.slower()) + 4;
        BeamEntity.show(wielder, BeamEntity.Kind.ATTACK, shot, shows);
        sound(wielder, IllumiarmSounds.BEAM, 0.45F, 1);
        shoot(wielder, Blow.ATTACK, shot, attack.damage().get(step % attack.damage().size()) * mirror.damage());
    }

    @Override
    public void skill(Wielder wielder, JsonObject json, double charge) {
        Form.Skill skill = Form.of(json).skill();
        Mirror.Ranged mirror = Mirror.of(wielder.mirror()).ranged();
        LightPath.Shot shot = shot(mirror, skill.reach(), skill.width(), skill.targets());
        BeamEntity.show(wielder, BeamEntity.Kind.SKILL, shot, SKILL_SHOWS);
        sound(wielder, IllumiarmSounds.SKILL, 0.9F, 1F - (float) charge * 0.2F);
        shoot(wielder, Blow.SKILL, shot, skill.damage() * mirror.damage() * (1 + mirror.charge() * charge));
    }

    @Override
    public void bloom(Wielder wielder, JsonObject json, int tick) {
        Form.Bloom bloom = Form.of(json).bloom();
        Mirror.Ranged mirror = Mirror.of(wielder.mirror()).ranged();
        LightPath.Shot shot = shot(mirror, bloom.reach(), bloom.width(), EVERYBODY);
        if (tick == 0) {
            BeamEntity.show(wielder, BeamEntity.Kind.BLOOM, shot, bloom.lasts());
        }
        if (tick % bloom.interval() == 0) {
            shoot(wielder, Blow.BLOOM, shot, bloom.damage() * mirror.damage());
        }
    }

    private static LightPath.Shot shot(Mirror.Ranged mirror, double reach, double width, int targets) {
        return new LightPath.Shot(mirror.beams(), mirror.spread(), reach, width, mirror.single() ? 1 : targets + mirror.pierces());
    }

    private static void shoot(Wielder wielder, Blow blow, LightPath.Shot shot, double damage) {
        Map<LivingEntity, List<Double>> targets = new LinkedHashMap<>();
        var player = wielder.player();
        for (LightPath.Beam beam : LightPath.beams(player, player.getEyePosition(), player.getViewVector(1), shot)) {
            beam.targets().forEach(target -> targets.computeIfAbsent(target, key -> new ArrayList<>()).add(damage));
        }
        wielder.strike(blow, targets);
    }

    static void sound(Wielder wielder, Supplier<SoundEvent> sound, float volume, float pitch) {
        var player = wielder.player();
        wielder.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound.get(), SoundSource.PLAYERS, volume,
            pitch * (0.95F + player.getRandom().nextFloat() * 0.1F));
    }
}
