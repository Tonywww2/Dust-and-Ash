package com.tonywww.dustandash.content.illumiarm.petal;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Blow;
import com.tonywww.dustandash.api.IllumiarmApi.Effect;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.IllumiarmConfig;
import com.tonywww.dustandash.content.illumiarm.IllumiarmSounds;
import com.tonywww.dustandash.content.illumiarm.Loadout;
import com.tonywww.dustandash.content.illumiarm.combat.Hits;
import com.tonywww.dustandash.content.illumiarm.combat.LightPath;
import com.tonywww.dustandash.content.illumiarm.combat.Marks;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.PartReader;
import com.tonywww.dustandash.content.illumiarm.part.Parts;
import com.tonywww.dustandash.platform.entity.PlatformEntities;
import com.tonywww.dustandash.platform.entity.StatusEffect;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** The effects of petals and reactions that come with the mod. Their options are explained in {@code docs/ILLUMIARM.md}. */
public final class Effects {
    private static final double MOST_DAMAGE = 10000;
    private static final double FARTHEST = 32;
    private static final int LONGEST = 12000;
    private static final int HALF_A_SECOND = 10;
    /** What one level of absorption is worth. */
    private static final double ABSORPTION_LEVEL = 4;

    private Effects() {
    }

    /** Does something with options that were read. */
    @FunctionalInterface
    private interface Doing<O> {
        void run(Wielder wielder, Moment moment, O options);
    }

    private record Typed<O>(Function<PartReader, O> reader, Doing<O> doing) implements Effect {
        @Override
        public void run(Wielder wielder, Moment moment, JsonObject options) {
            doing.run(wielder, moment, reader.apply(PartReader.of(options, problem -> { })));
        }

        @Override
        public void check(JsonObject options, Consumer<String> problems) {
            reader.apply(PartReader.of(options, problems));
        }
    }

    /**
     * An effect that takes place somewhere, for a while.
     *
     * @param damage as a factor of the damage of the Illumiarm, each time
     * @param every  ticks from one time to the next
     */
    private record Field(double radius, double damage, int ticks, int every) {
        private static Function<PartReader, Field> of(double radius, double damage, int ticks, int every) {
            return in -> new Field(in.number("radius", radius, 0, FARTHEST), in.number("damage", damage, 0, MOST_DAMAGE), in.whole("ticks", ticks, 1, LONGEST),
                in.whole("every", every, 1, LONGEST));
        }
    }

    private record Pull(Field field, double pull) {
    }

    private record Healing(double radius, double health, int ticks, int every) {
    }

    private record Spread(double radius, int targets) {
    }

    private record Stronger(double strength, double most) {
    }

    private record Promise(double damage, int ticks) {
    }

    private record Absorption(double health, int ticks) {
    }

    private record Strike(double damage, boolean ignoresArmor) {
    }

    private record Mote(double light, int ticks) {
    }

    public static void register() {
        ofPetals();
        ofLight();
        ofReactions();
    }

    private static <O> void add(String name, Function<PartReader, O> reader, Doing<O> doing) {
        IllumiarmApi.registerEffect("dustandash:" + name, new Typed<>(reader, doing));
    }

    private static void ofPetals() {
        add("ring", Field.of(4, 1.2, 8, 1), (wielder, moment, field) -> ring(wielder, middle(wielder.player()), field, LightFieldEntity.Kind.RING));
        add("burst", Field.of(3, 1, 8, 1), (wielder, moment, field) -> ring(wielder, place(moment), field, LightFieldEntity.Kind.BURST));
        add("random", in -> in.all("effects").stream().map(PartReader::json).peek(Effects::checkNested).toList(), (wielder, moment, effects) -> {
            if (!effects.isEmpty()) {
                JsonObject chosen = effects.get(wielder.level().getRandom().nextInt(effects.size()));
                IllumiarmApi.effect(chosen.get("type").getAsString()).run(wielder, moment, chosen);
            }
        });
        add("gather", in -> new Pull(Field.of(5, 0.25, 30, HALF_A_SECOND).apply(in), in.number("pull", 0.35, 0, 5)), (wielder, moment, options) -> {
            Field field = options.field();
            Vec3 place = place(moment);
            LightFieldEntity.start(wielder, LightFieldEntity.Kind.WHIRL, place, field.radius(), field.ticks(), color(wielder, true), age -> {
                List<LivingEntity> around = LightPath.around(wielder.player(), place, field.radius());
                around.stream().filter(target -> !Hits.isBoss(target)).forEach(target -> pull(target, place, options.pull()));
                if (age % field.every() == 0) {
                    strike(wielder, around, field.damage());
                }
            });
        });
        add("falling_light", Field.of(2.5, 1.6, 12, 1), (wielder, moment, field) -> {
            LivingEntity target = moment.target();
            Vec3 place = target == null ? moment.place() : target.position();
            LightFieldEntity.start(wielder, LightFieldEntity.Kind.FALLING, place, field.radius(), field.ticks(), color(wielder, true), age -> {
                if (age == field.ticks() - 1) {
                    ring(wielder, place, new Field(field.radius(), field.damage(), HALF_A_SECOND, 1), LightFieldEntity.Kind.BURST);
                }
            });
        });
        add("heal_field", Effects::healing, (wielder, moment, options) -> {
            Vec3 place = wielder.player().position();
            LightFieldEntity.start(wielder, LightFieldEntity.Kind.HEALING, place, options.radius(), options.ticks(), color(wielder, false), age -> {
                if (age % options.every() == 0) {
                    heal(wielder, place, options);
                }
            });
        });
    }

    private static void ofLight() {
        add("restore_light", in -> in.number("light", 5, 0, MOST_DAMAGE), (wielder, moment, light) -> wielder.addLight(light));
        add("free_skill", in -> true, (wielder, moment, nothing) -> wielder.freeSkill());
        add("block_skills", in -> in.whole("ticks", 100, 0, LONGEST), (wielder, moment, ticks) -> wielder.blockSkills(ticks));
        add("gain_bloom", in -> in.whole("cells", 1, 1, 20), (wielder, moment, cells) -> wielder.addBloom(cells));
        add("drop_light", in -> new Mote(in.number("light", 10, 0, MOST_DAMAGE), in.whole("ticks", 200, 1, LONGEST)),
            (wielder, moment, options) -> LightMoteEntity.drop(wielder, place(moment), options.ticks(), color(wielder, false), () -> wielder.addLight(options.light())));
    }

    private static void ofReactions() {
        add("share_healing", Effects::healing, (wielder, moment, options) -> heal(wielder, wielder.player().position(), options));
        add("strengthen_mark", in -> new Stronger(in.number("strength", 0.3, 0, 10), in.number("most", 1.5, 0, 10)), (wielder, moment, options) -> {
            if (moment.target() != null) {
                Marks.strengthen(moment.target(), options.strength(), options.most());
            }
        });
        add("spread_mark", in -> new Spread(in.number("radius", 4, 0, FARTHEST), in.whole("targets", 3, 1, 100)), (wielder, moment, options) -> {
            LivingEntity target = moment.target();
            Mark mark = target == null ? null : Marks.of(target);
            if (mark != null) {
                double strength = Marks.strength(target);
                LightPath.around(wielder.player(), place(moment), options.radius()).stream().filter(other -> other != target)
                    .sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(options.targets()).forEach(other -> Marks.put(wielder, other, mark, strength));
            }
        });
        add("scorch", Field.of(2.5, 0.3, 60, HALF_A_SECOND), (wielder, moment, field) -> {
            Vec3 place = moment.place();
            LightFieldEntity.start(wielder, LightFieldEntity.Kind.SCORCH, place, field.radius(), field.ticks(), color(wielder, true), age -> {
                if (age % field.every() == 0) {
                    strike(wielder, LightPath.around(wielder.player(), place, field.radius()), field.damage());
                }
            });
        });
        add("sure_critical", in -> new Promise(in.number("damage", 1.5, 1, 100), in.whole("ticks", 100, 1, LONGEST)), (wielder, moment, options) -> {
            if (moment.target() != null) {
                Marks.promiseCritical(moment.target(), options.damage(), options.ticks());
            }
        });
        add("finish_burn", in -> in.number("bonus", 0.5, 0, 100), (wielder, moment, bonus) -> {
            if (moment.target() != null && wielder.damage() > 0) {
                wielder.strike(moment.target(), Marks.burnLeft(moment.target()) * (1 + bonus) / (wielder.damage() / IllumiarmConfig.damageMultiplier()), false);
            }
        });
        add("absorption", in -> new Absorption(in.number("health", 4, 0, 1000), in.whole("ticks", 200, 1, LONGEST)), (wielder, moment, options) -> {
            int levels = (int) Math.round(options.health() / ABSORPTION_LEVEL);
            if (levels > 0) {
                wielder.player().addEffect(StatusEffect.ABSORPTION.of(options.ticks(), levels - 1));
            }
        });
        add("strike", in -> new Strike(in.number("damage", 1, 0, MOST_DAMAGE), in.flag("ignores_armor", false)), (wielder, moment, options) -> {
            if (moment.target() != null) {
                wielder.strike(moment.target(), options.damage(), options.ignoresArmor());
            }
        });
        add("hold", in -> in.whole("ticks", 20, 1, LONGEST), (wielder, moment, ticks) -> {
            if (moment.target() != null) {
                Marks.hold(moment.target(), ticks);
            }
        });
    }

    /** One of a list has to be as good as one that stands on its own. */
    private static void checkNested(JsonObject json) {
        String type = PartReader.of(json, problem -> { }).needed("type");
        if (IllumiarmApi.effect(type) == null) {
            throw new IllegalArgumentException("there is no effect \"" + type + "\"");
        }
    }

    private static Healing healing(PartReader in) {
        return new Healing(in.number("radius", 4, 0, FARTHEST), in.number("health", 1, 0, 1000), in.whole("ticks", 100, 1, LONGEST), in.whole("every", 20, 1, LONGEST));
    }

    private static Vec3 middle(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() / 2, 0);
    }

    /** Where it happens: at the middle of the target, if there is one. */
    private static Vec3 place(Moment moment) {
        return moment.target() == null ? moment.place() : middle(moment.target());
    }

    private static int color(Wielder wielder, boolean ofSkills) {
        Parts parts = Parts.of(wielder.player().level());
        Loadout loadout = Loadout.of(wielder.illumiarm(), parts);
        return loadout == null ? Loadout.PLAIN_LIGHT : loadout.color(parts, ofSkills);
    }

    private static void strike(Wielder wielder, List<LivingEntity> targets, double damage) {
        Map<LivingEntity, List<Double>> hits = new LinkedHashMap<>();
        targets.forEach(target -> hits.put(target, List.of(damage)));
        wielder.strike(Blow.EFFECT, hits);
    }

    private static void ring(Wielder wielder, Vec3 place, Field field, LightFieldEntity.Kind kind) {
        LightFieldEntity.start(wielder, kind, place, field.radius(), field.ticks(), color(wielder, true), age -> { });
        wielder.level().playSound(null, place.x(), place.y(), place.z(), IllumiarmSounds.RING.get(), SoundSource.PLAYERS, 0.7F, 1F);
        strike(wielder, LightPath.around(wielder.player(), place, field.radius()), field.damage());
    }

    private static void pull(LivingEntity target, Vec3 to, double power) {
        Vec3 way = to.subtract(target.position());
        double distance = way.length();
        if (distance > 0.7) {
            Vec3 speed = target.getDeltaMovement();
            Vec3 wanted = way.scale(power / distance);
            target.setDeltaMovement(speed.x() * 0.5 + wanted.x() * 0.5, speed.y(), speed.z() * 0.5 + wanted.z() * 0.5);
            PlatformEntities.tellSpeed(target);
        }
    }

    /** The player, and everyone of their team and their pets around. */
    private static void heal(Wielder wielder, Vec3 place, Healing healing) {
        Player player = wielder.player();
        List<LivingEntity> friends = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, new AABB(place, place).inflate(healing.radius()),
            other -> other != player && Hits.isFriend(player, other)));
        friends.add(player);
        friends.stream().filter(friend -> friend.isAlive() && friend.distanceToSqr(place) <= healing.radius() * healing.radius())
            .forEach(friend -> friend.heal((float) healing.health()));
    }
}
