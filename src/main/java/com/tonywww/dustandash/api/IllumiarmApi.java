package com.tonywww.dustandash.api;

import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * What other mods can do with the Illumiarm. Its parts are files of a data pack, {@code data/<namespace>/illumiarm/}, which
 * {@code docs/ILLUMIARM.md} explains; what the files name is code, and more of it can be registered here: actions of forms, triggers
 * and effects of petals and reactions, and sources of light. Register while your mod is constructed. Everything else happens on the
 * server.
 */
public final class IllumiarmApi {
    private static final Map<String, Action> ACTIONS = new ConcurrentHashMap<>();
    private static final Map<String, Trigger> TRIGGERS = new ConcurrentHashMap<>();
    private static final Map<String, Effect> EFFECTS = new ConcurrentHashMap<>();
    private static final Map<String, LightSource> SOURCES = new ConcurrentHashMap<>();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    @Nullable
    private static Illumiarms illumiarms;

    private IllumiarmApi() {
    }

    /** What a hit is part of. */
    public enum Blow {
        /** It brings back light. */
        ATTACK,
        SKILL,
        BLOOM,
        /** An effect. It neither leaves a mark nor counts for the combo. */
        EFFECT
    }

    /** A player with an Illumiarm in the hand. */
    public interface Wielder {
        ServerPlayer player();

        ServerLevel level();

        ItemStack illumiarm();

        /** What is on it. */
        Build build();

        /** The mirror as its file describes it, and empty without one: an action should do what it says. */
        JsonObject mirror();

        double light();

        double maximumLight();

        /** Gives light, or takes it if negative. */
        void addLight(double amount);

        /** From 0 to 100. */
        double radiance();

        /** The full cells for a bloom. */
        int bloom();

        /** Fills cells, but not twice within a short time. */
        void addBloom(int cells);

        int combo();

        /** No skills for so many ticks. */
        void blockSkills(int ticks);

        /** The skill that is being asked about ({@link Moment.Kind#COST}) takes no light. */
        void freeSkill();

        /** How far a charge has got, from 0 to 1. */
        double charge();

        /** What a hit with the factor 1 does, before the armor of the target. */
        double damage();

        /**
         * Hits everybody in {@code targets} at once. All rules hold: beams that meet, too many targets, bosses, players, marks and reactions.
         *
         * @param targets for everybody the factors of all the beams that reach them
         * @return how many were hurt
         */
        int strike(Blow blow, Map<LivingEntity, ? extends Collection<Double>> targets);

        /** Hits one target as an effect, right after another hit if need be. */
        boolean strike(LivingEntity target, double factor, boolean ignoresArmor);
    }

    /** Something has happened, or is about to. */
    public record Moment(Kind kind, @Nullable LivingEntity target, Vec3 place, int count, String id) {
        public enum Kind {
            /** An attack or a skill has hit; {@code count} is the combo. */
            HIT,
            /** {@code target} is dead. */
            KILL,
            /** The light for a skill is about to be counted; {@code count} says the how manieth it is since the last change of form, from 1 on. */
            COST,
            /** The same skill is being used. */
            SKILL,
            /** The form is now {@code id}. */
            SWITCH,
            /** The reaction {@code id}. */
            REACTION,
            BLOOM,
            /** The radiance has reached its top. */
            OVEREXPOSED
        }
    }

    /** What a form does. {@code form} is its whole file. */
    public interface Action {
        /** An attack, as often as the form allows while the button is held. {@code step} counts those that follow each other, from 0 on. */
        void attack(Wielder wielder, JsonObject form, int step);

        /** A skill that is paid for. {@code charge} is 0 when it was just ready, and 1 when nothing more can be gained by waiting. */
        void skill(Wielder wielder, JsonObject form, double charge);

        /** Every tick of a bloom, from 0 on, as many as the form says. */
        void bloom(Wielder wielder, JsonObject form, int tick);
    }

    /** Says whether a petal acts now. */
    @FunctionalInterface
    public interface Trigger {
        boolean matches(Wielder wielder, Moment moment, JsonObject options);

        /** When the data packs are loaded: tells what is wrong with the options. Throws an exception if they are of no use at all. */
        default void check(JsonObject options, Consumer<String> problems) {
        }
    }

    /** Does something. */
    @FunctionalInterface
    public interface Effect {
        void run(Wielder wielder, Moment moment, JsonObject options);

        /** As {@link Trigger#check}. */
        default void check(JsonObject options, Consumer<String> problems) {
        }
    }

    /** Pays for the skills of a core that names it. */
    public interface LightSource {
        /** How much there is now. {@code core} is the file of the core. */
        double available(ServerPlayer player, ItemStack illumiarm, JsonObject core);

        /** How much there can be. */
        double maximum(ServerPlayer player, ItemStack illumiarm, JsonObject core);

        void take(ServerPlayer player, ItemStack illumiarm, JsonObject core, double amount);
    }

    /** Learns what happens. */
    public interface Listener {
        default void hit(Wielder wielder, LivingEntity target, Blow blow, float amount) {
        }

        default void switched(Wielder wielder, String form) {
        }

        default void reacted(Wielder wielder, LivingEntity target, String reaction) {
        }

        default void bloomed(Wielder wielder, String form) {
        }
    }

    /** A part on an Illumiarm: its name, and the item that it was. */
    public record Installed(String part, String item) {
    }

    /**
     * What is on an Illumiarm. Parts whose files are gone are still in it, but do nothing.
     *
     * @param form which of the forms is used, from 0 on
     */
    public record Build(List<Installed> forms, @Nullable Installed mirror, @Nullable Installed core, List<Installed> petals, int form) {
        public static final Build EMPTY = new Build(List.of(), null, null, List.of(), 0);

        public Build {
            forms = List.copyOf(forms);
            petals = List.copyOf(petals);
        }

        public Build withForm(int which) {
            return new Build(forms, mirror, core, petals, which);
        }
    }

    /** What Dust and Ash itself provides. */
    public interface Illumiarms {
        boolean isIllumiarm(ItemStack stack);

        Build read(ItemStack stack);

        void write(ItemStack stack, Build build);

        @Nullable
        Wielder wielder(ServerPlayer player);
    }

    /** {@code name} is {@code "yourmod:action"}. */
    public static void registerAction(String name, Action action) {
        register(ACTIONS, name, action);
    }

    public static void registerTrigger(String name, Trigger trigger) {
        register(TRIGGERS, name, trigger);
    }

    public static void registerEffect(String name, Effect effect) {
        register(EFFECTS, name, effect);
    }

    public static void registerSource(String name, LightSource source) {
        register(SOURCES, name, source);
    }

    private static <T> void register(Map<String, T> all, String name, T one) {
        if (!name.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || all.putIfAbsent(name, one) != null) {
            throw new IllegalArgumentException("Not a new name: " + name);
        }
    }

    public static void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    /** What is registered under a name, or null. */
    @Nullable
    public static Action action(String name) {
        return ACTIONS.get(name);
    }

    @Nullable
    public static Trigger trigger(String name) {
        return TRIGGERS.get(name);
    }

    @Nullable
    public static Effect effect(String name) {
        return EFFECTS.get(name);
    }

    @Nullable
    public static LightSource source(String name) {
        return SOURCES.get(name);
    }

    public static boolean isIllumiarm(ItemStack stack) {
        return provided().isIllumiarm(stack);
    }

    /** What is on an Illumiarm; {@link Build#EMPTY} for anything else. */
    public static Build build(ItemStack illumiarm) {
        return provided().read(illumiarm);
    }

    /** Changes what is on an Illumiarm. Nothing checks whether it fits. */
    public static void setBuild(ItemStack illumiarm, Build build) {
        provided().write(illumiarm, build);
    }

    /** The player as someone who fights with the Illumiarm in the main hand; null if there is none. */
    @Nullable
    public static Wielder wielder(ServerPlayer player) {
        return provided().wielder(player);
    }

    private static Illumiarms provided() {
        if (illumiarms == null) {
            throw new IllegalStateException("Dust and Ash has not started yet");
        }
        return illumiarms;
    }

    /** Dust and Ash itself does this. */
    public static void provide(Illumiarms provider) {
        illumiarms = provider;
    }

    /** Dust and Ash itself calls the listeners. */
    public static void tell(Consumer<Listener> what) {
        LISTENERS.forEach(what);
    }
}
