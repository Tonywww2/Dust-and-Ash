package com.tonywww.dustandash.content.boss;

import com.tonywww.dustandash.content.boss.rules.BossAdaptation.Rules;
import com.tonywww.dustandash.content.boss.rules.BossFight.Damage;
import com.tonywww.dustandash.content.boss.rules.BossMoves.Move;
import com.tonywww.dustandash.platform.PlatformConfig;
import com.tonywww.dustandash.platform.PlatformConfig.BooleanValue;
import com.tonywww.dustandash.platform.PlatformConfig.DoubleValue;
import com.tonywww.dustandash.platform.PlatformConfig.IntValue;
import com.tonywww.dustandash.platform.PlatformConfig.ListValue;
import com.tonywww.dustandash.platform.PlatformConfig.Section;
import com.tonywww.dustandash.platform.PlatformConfig.TextValue;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Options of the final boss: how strong it is, and on the client how it is shown. */
public final class BossConfig {
    public static final Fight FIGHT = new Fight(PlatformConfig.common().section("Boss", "The final boss, the Avatar of Azathoth"));
    public static final Show SHOW = new Show(PlatformConfig.client().section("Boss", "How the final boss is shown"));

    private BossConfig() {
    }

    static void bootstrap() {
    }

    /** Applies to a boss from when it is made. */
    public static final class Fight {
        private static final String LIGHT = "2+50%";
        private static final String MIDDLE = "3+75%";
        private static final String HEAVY = "4+100%";

        public final DoubleValue health;
        public final DoubleValue healthPerExtraPlayer;
        public final DoubleValue attackDamage;
        public final BooleanValue limitDimensions;
        public final ListValue dimensions;
        public final BooleanValue usesWork;
        public final IntValue minutesToTryAgain;
        private final TextValue ringDamage;
        private final Map<Move, TextValue> damages = new EnumMap<>(Move.class);
        private final BooleanValue changesTempo;
        private final BooleanValue changesBody;
        private final IntValue movesPerLesson;

        private Fight(Section section) {
            this.health = section
                .comment("\nThe health of all four phases together. The game shows no more than 1024; beyond that, blows take as much less. Default: 300")
                .defineInRange("health", 300D, 4D, 1000000D);
            this.healthPerExtraPlayer = section
                .comment("\nHow much of that is added for each player after the first who fights it. 0.55 is 55%. Range[0, 100] Default: 0.55")
                .defineInRange("healthPerExtraPlayer", 0.55D, 0D, 100D);
            this.attackDamage = section
                .comment("\nThe attack damage that the damage of the moves refers to. Default: 20")
                .defineInRange("attackDamage", 20D, 0D, 1000000D);
            Section summoning = section.section("Summoning", "How and where it can be summoned. One that is there already stays");
            this.limitDimensions = summoning
                .comment("\nWhether it can only be summoned in the dimensions listed below. Default: false")
                .define("limitDimensions", false);
            this.dimensions = summoning
                .comment("\nThe dimensions it can be summoned in if limitDimensions is true. Default: [\"minecraft:overworld\"]")
                .defineList("dimensions", List.of("minecraft:overworld"), text -> PlatformIdentifier.tryParse(text) != null);
            this.usesWork = summoning
                .comment("\nWhether those who call it have to build something, which it becomes in the end. If not, it is a small house. Default: true")
                .define("usesWork", true);
            this.minutesToTryAgain = summoning
                .comment("\nFor how many minutes the arena stays after a lost fight when nobody is there. Range[0, 1440] Default: 10")
                .defineInRange("minutesToTryAgain", 10, 0, 1440);
            Section adaptation = section.section("Adaptation", "It watches how its opponents fight, and changes");
            this.changesTempo = adaptation
                .comment("\nWhether it gets quicker against those it never hits, and slower against those it always hits. Default: true")
                .define("changesTempo", true);
            this.changesBody = adaptation
                .comment("\nWhether it grows another kind of body against those who keep away, stay close, run, fly or are hit a lot. Default: true")
                .define("changesBody", true);
            this.movesPerLesson = adaptation
                .comment("\nAfter how many moves it draws its conclusions. Range[1, 100] Default: 4")
                .defineInRange("movesPerLesson", 4, 1, 100);
            Section damage = section.section("Damage",
                "Damage of each move before armor: a fixed amount and a share of the attack damage. \"5+35%\" is 5 and 35% of the attack damage");
            this.ringDamage = damage
                .comment("\nBefore it comes: the ring of blocks that closes. Default: " + LIGHT).define("ring", LIGHT, Fight::isDamage);
            damage(damage, Move.ROLL, LIGHT, "Line: rolls over a strip of the ground");
            damage(damage, Move.LOOP, HEAVY, "Line: drops flat onto the ground");
            damage(damage, Move.SWEEP, LIGHT, "Line: sweeps once around");
            damage(damage, Move.SPIKE, MIDDLE, "Line: stabs at the ground");
            damage(damage, Move.CUT, MIDDLE, "Surface: cuts along a line");
            damage(damage, Move.SLAM, HEAVY, "Surface: falls on its face");
            damage(damage, Move.FLIP, MIDDLE, "Surface: swings around its foot");
            damage(damage, Move.PRESS, MIDDLE, "Solid: the ring of blocks after it has jumped");
            damage(damage, Move.SINK, MIDDLE, "Solid: the ground that rises");
            damage(damage, Move.ECHO, LIGHT, "Solid: walks where its opponent has just been");
            damage(damage, Move.ARC, MIDDLE, "Solid: cuts along a curve");
            damage(damage, Move.EVERT, MIDDLE, "Hypercube: turns itself inside out");
            damage(damage, Move.PASS, HEAVY, "Hypercube: comes from a direction nobody can see");
            damage(damage, Move.UNFOLD, HEAVY, "Hypercube: unfolds into its net");
            damage(damage, Move.WRAP, HEAVY, "Hypercube: leaves the arena on one side and comes back on the other");
            damage(damage, Move.NULLIFY, "6+150%", "Before the last phase: for everyone outside of the ground that is left");
        }

        private void damage(Section section, Move move, String value, String what) {
            damages.put(move, section.comment("\n" + what + ". Default: " + value).define(move.name().toLowerCase(Locale.ROOT), value, Fight::isDamage));
        }

        private static boolean isDamage(String text) {
            try {
                Damage.parse(text);
                return true;
            } catch (IllegalArgumentException wrong) {
                return false;
            }
        }

        public boolean canBeSummonedIn(Level level) {
            return !limitDimensions.get() || dimensions.get().stream()
                .anyMatch(id -> ResourceKey.create(Registries.DIMENSION, PlatformIdentifier.parse(id)).equals(level.dimension()));
        }

        /** What every move that strikes does. */
        public Map<Move, Damage> damages() {
            Map<Move, Damage> read = new EnumMap<>(Move.class);
            damages.forEach((move, value) -> read.put(move, Damage.parse(value.get())));
            return read;
        }

        /** What the ring of blocks does that closes before it comes. */
        public Damage ringDamage() {
            return Damage.parse(ringDamage.get());
        }

        Rules adaptation() {
            Rules usual = Rules.DEFAULT;
            return new Rules(changesTempo.get(), changesBody.get(), movesPerLesson.get(), usual.manyHits(), usual.fewHits(), usual.earlyBeats(),
                usual.far(), usual.shots(), usual.pressing(), usual.fast(), usual.struck(), usual.up());
        }
    }

    /** Only the client reads these. */
    public static final class Show {
        public final IntValue effects;
        public final IntValue cameraShake;
        public final BooleanValue changesSky;

        private Show(Section section) {
            this.effects = section
                .comment("\nHow many pieces, cracks and shadows there are, in percent. What warns of a blow is always shown. Range[0, 100] Default: 100")
                .defineInRange("effects", 100, 0, 100);
            this.cameraShake = section
                .comment("\nHow much the view shakes when it strikes, in percent. Range[0, 200] Default: 100")
                .defineInRange("cameraShake", 100, 0, 200);
            this.changesSky = section
                .comment("\nWhether the sky, the fog and the surroundings change during the fight. Default: true")
                .define("changesSky", true);
        }
    }
}
