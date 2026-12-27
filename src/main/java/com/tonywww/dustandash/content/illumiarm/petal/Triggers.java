package com.tonywww.dustandash.content.illumiarm.petal;

import com.google.gson.JsonObject;
import com.tonywww.dustandash.api.IllumiarmApi;
import com.tonywww.dustandash.api.IllumiarmApi.Moment;
import com.tonywww.dustandash.api.IllumiarmApi.Trigger;
import com.tonywww.dustandash.api.IllumiarmApi.Wielder;
import com.tonywww.dustandash.content.illumiarm.part.PartReader;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** The triggers that come with the mod. Their options are explained in {@code docs/ILLUMIARM.md}. */
public final class Triggers {
    private static final int OFTEN = 1000;

    private Triggers() {
    }

    /** Asks options that are read once, when a moment comes, or when a file is checked. */
    @FunctionalInterface
    private interface Asking<O> {
        boolean matches(Wielder wielder, Moment moment, O options);
    }

    private record Typed<O>(Function<PartReader, O> reader, Asking<O> asking) implements Trigger {
        @Override
        public boolean matches(Wielder wielder, Moment moment, JsonObject options) {
            return asking.matches(wielder, moment, reader.apply(PartReader.of(options, problem -> { })));
        }

        @Override
        public void check(JsonObject options, Consumer<String> problems) {
            reader.apply(PartReader.of(options, problems));
        }
    }

    /** @param forms how many forms have to be on the Illumiarm, or 0 if that does not matter */
    private record Counting(int every, int forms) {
    }

    public static void register() {
        IllumiarmApi.registerTrigger("dustandash:combo", new Typed<>(
            in -> new Counting(in.whole("every", 1, 1, OFTEN), in.whole("forms", 0, 0, OFTEN)),
            (wielder, moment, options) -> moment.kind() == Moment.Kind.HIT && moment.count() % options.every() == 0
                && (options.forms() == 0 || wielder.build().forms().size() == options.forms())));
        // Before the light is counted, so that the skill can be free.
        IllumiarmApi.registerTrigger("dustandash:skill_after_switch",
            (wielder, moment, options) -> moment.kind() == Moment.Kind.COST && moment.count() == 1);
        IllumiarmApi.registerTrigger("dustandash:reaction", new Typed<>(in -> in.text("reaction", ""),
            (wielder, moment, reaction) -> moment.kind() == Moment.Kind.REACTION && (reaction.isEmpty() || reaction.equals(moment.id()))));
        simple("kill", moment -> moment.kind() == Moment.Kind.KILL);
        simple("skill", moment -> moment.kind() == Moment.Kind.SKILL);
        simple("switch", moment -> moment.kind() == Moment.Kind.SWITCH);
        simple("bloom", moment -> moment.kind() == Moment.Kind.BLOOM);
        simple("overexposed", moment -> moment.kind() == Moment.Kind.OVEREXPOSED);
    }

    private static void simple(String name, Predicate<Moment> matches) {
        IllumiarmApi.registerTrigger("dustandash:" + name, (wielder, moment, options) -> matches.test(moment));
    }
}
