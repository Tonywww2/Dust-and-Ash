package com.tonywww.dustandash;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.content.illumiarm.part.Body;
import com.tonywww.dustandash.content.illumiarm.part.Core;
import com.tonywww.dustandash.content.illumiarm.part.Form;
import com.tonywww.dustandash.content.illumiarm.part.Mark;
import com.tonywww.dustandash.content.illumiarm.part.Mirror;
import com.tonywww.dustandash.content.illumiarm.part.Part;
import com.tonywww.dustandash.content.illumiarm.part.PartReader;
import com.tonywww.dustandash.content.illumiarm.part.Petal;
import com.tonywww.dustandash.content.illumiarm.part.Reaction;
import com.tonywww.dustandash.content.illumiarm.rules.HitRules;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The parts of Illumiarms that come with the mod, {@code data/dustandash/illumiarm}: that nothing in the files is wrong, that every
 * name leads somewhere, that each part is explained in both languages, and that they are as strong as the design says.
 */
class IllumiarmFilesTest {
    private static final Path RESOURCES = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources");
    private static final Path PARTS = RESOURCES.resolve("data/dustandash/illumiarm");
    private static final String OWN = "dustandash:";
    private static final List<String> LANGUAGES = List.of("zh_cn", "en_us");
    /** What a text takes from a file, see {@code IllumiarmTooltips}. */
    private static final Pattern VALUE = Pattern.compile("\\{([a-z0-9_.]+)(?:\\|([^}]*))?}");
    private static final List<String> FORMATS = List.of("", "*", "%", "*%", "s", "*s", "d", "*d");
    /** How far the damage may be from the design. */
    private static final double TOLERANCE = 0.08;
    /** Ticks that the thrust of a blade takes. */
    private static final double THRUST = 10;

    private static final List<String> PROBLEMS = new ArrayList<>();
    private static final Map<String, JsonObject> FILES = new TreeMap<>();
    private static Map<String, Body> bodies;
    private static Map<String, Form> forms;
    private static Map<String, Mirror> mirrors;
    private static Map<String, Core> cores;
    private static Map<String, Mark> marks;
    private static Map<String, Petal> petals;
    private static Map<String, Reaction> reactions;

    @BeforeAll
    static void read() throws IOException {
        bodies = read(Part.Kind.BODY, Body::read);
        forms = read(Part.Kind.FORM, Form::read);
        mirrors = read(Part.Kind.MIRROR, Mirror::read);
        cores = read(Part.Kind.CORE, Core::read);
        marks = read(Part.Kind.MARK, Mark::read);
        petals = read(Part.Kind.PETAL, Petal::read);
        reactions = read(Part.Kind.REACTION, Reaction::read);
    }

    private static <P extends Part> Map<String, P> read(Part.Kind kind, BiFunction<String, PartReader, P> reader) throws IOException {
        Map<String, P> parts = new TreeMap<>();
        try (Stream<Path> files = Files.list(PARTS.resolve(kind.folder()))) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString().replace(".json", "");
                JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                FILES.put(kind.folder() + "." + name, json);
                parts.put(OWN + name, reader.apply(OWN + name, PartReader.of(json, problem -> PROBLEMS.add(kind.folder() + "/" + name + ": " + problem))));
            }
        }
        return parts;
    }

    /** What triggers and effects say about their options needs the game, see {@code illumiarm/files} of the game tests. */
    @Test
    void nothingIsWrong() {
        assertEquals(List.of(), PROBLEMS);
        petals.values().forEach(petal -> assertTrue(!petal.effects().isEmpty(), petal.id() + " does nothing"));
        reactions.values().forEach(reaction -> assertTrue(!reaction.effects().isEmpty(), reaction.id() + " does nothing"));
    }

    /** What a wrong number comes to, so that somebody who changes a file learns of it. */
    @Test
    void aWrongNumberIsReportedAndCountsAsUsual() {
        List<String> problems = new ArrayList<>();
        JsonObject json = JsonParser.parseString("{\"item\": \"a:b\", \"light\": -3, \"damage\": \"much\", \"form_slots\": 2.5}").getAsJsonObject();
        Body body = Body.read("a:b", PartReader.of(json, problems::add));
        assertEquals(100, body.light());
        assertEquals(4, body.damage());
        assertEquals(1, body.formSlots());
        assertEquals(3, problems.size(), problems.toString());
        assertTrue(problems.stream().anyMatch(problem -> problem.contains("\"light\"") && problem.contains("-3")), problems.toString());
    }

    @Test
    void namesLeadSomewhere() throws IOException {
        JsonObject names = language(LANGUAGES.get(0));
        List<String> items = new ArrayList<>();
        Stream.of(bodies, forms, mirrors, cores, petals).flatMap(parts -> parts.values().stream()).forEach(part -> {
            assertTrue(names.has("item." + part.item().replace(':', '.')), part.id() + " is no item: " + part.item());
            assertTrue(!items.contains(part.item()), "Two parts are " + part.item());
            items.add(part.item());
        });
        cores.values().forEach(core -> assertTrue(marks.containsKey(core.attack()) && marks.containsKey(core.skill()), core.id()));
        reactions.values().forEach(reaction -> assertTrue(marks.containsKey(reaction.first()) && marks.containsKey(reaction.second()), reaction.id()));
    }

    /** Each core with two elements sets off the reaction of its name, and there is a core for every element and every reaction. */
    @Test
    void coresCoverAllElementsAndReactions() {
        marks.keySet().forEach(mark -> assertTrue(cores.containsKey(mark) && cores.get(mark).attack().equals(mark) && cores.get(mark).skill().equals(mark), mark));
        reactions.values().forEach(reaction -> {
            Core core = cores.get(reaction.id());
            assertNotNull(core, "No core for " + reaction.id());
            assertEquals(reaction.first() + " " + reaction.second(), core.attack() + " " + core.skill(), core.id());
        });
        assertEquals(marks.size() + reactions.size(), cores.size());
    }

    /** One dust in one light makes one petal, and between dark and bright a flower waits. */
    @Test
    void everyFlowerIsItsOwn() {
        for (int light = 0; light <= 15; light++) {
            Map<String, String> seen = new TreeMap<>();
            for (Petal petal : petals.values()) {
                assertNotNull(petal.flower(), petal.id());
                if (petal.flower().likes(light)) {
                    String other = seen.put(petal.flower().dust(), petal.id());
                    assertTrue(other == null, petal.id() + " and " + other + " both grow in light " + light);
                }
            }
            assertTrue(light <= 7 || light >= 12 || seen.keySet().equals(java.util.Set.of("")), "Light " + light + " is good for " + seen);
        }
        petals.values().forEach(petal -> assertEquals(petal.cost() * 10 * 60 * 20, 4 * petal.flower().stageTicks(), petal.id() + " takes ten minutes for each COST"));
    }

    /** Whoever reads what a part does sees the numbers of its file. */
    @Test
    void everythingIsExplained() throws IOException {
        for (String name : LANGUAGES) {
            JsonObject texts = language(name);
            FILES.forEach((part, json) -> {
                String key = "illumiarm.dustandash." + part;
                if (part.startsWith("marks.") || part.startsWith("reactions.") || part.startsWith("forms.")) {
                    assertTrue(texts.has(key), name + " has no " + key);
                }
                if (!part.startsWith("cores.")) {
                    assertTrue(texts.has(key + ".detail.1"), name + " has no " + key + ".detail.1");
                }
                if (part.matches("(bodies|forms|mirrors|petals)\\..*")) {
                    assertTrue(texts.has(key + ".summary"), name + " has no " + key + ".summary");
                }
                for (int number = 1; texts.has(key + ".detail." + number); number++) {
                    String text = texts.get(key + ".detail." + number).getAsString();
                    Matcher value = VALUE.matcher(text);
                    while (value.find()) {
                        assertTrue(isNumber(json, value.group(1)), name + ", " + key + ".detail." + number + ": " + part + " has no number " + value.group(1));
                        assertTrue(FORMATS.contains(value.group(2) == null ? "" : value.group(2)), key + " has a strange " + value.group());
                    }
                    assertTrue(!VALUE.matcher(text).replaceAll("").matches(".*[{}|].*"), name + ", " + key + ".detail." + number + ": " + text);
                }
            });
        }
    }

    private static boolean isNumber(JsonObject json, String path) {
        JsonElement at = json;
        for (String step : path.split("\\.")) {
            if (at.isJsonObject() && at.getAsJsonObject().has(step)) {
                at = at.getAsJsonObject().get(step);
            } else if (at.isJsonArray() && step.matches("\\d+") && Integer.parseInt(step) < at.getAsJsonArray().size()) {
                at = at.getAsJsonArray().get(Integer.parseInt(step));
            } else {
                return false;
            }
        }
        return at.isJsonPrimitive() && at.getAsJsonPrimitive().isNumber();
    }

    /** Damage a second, with attacks alone and with all skills. A sword of the same time does 12.8, later 18. */
    @Test
    void damageIsAsDesigned() {
        check("ash_steel_illumiarm", "pierce", 8, 11.5);
        check("ash_steel_melee_illumiarm", "blade", 10, 15);
        check("titanium_illumiarm", "pierce", 11, 16);
        check("titanium_melee_illumiarm", "blade", 14, 21);
    }

    private static void check(String body, String form, double attacks, double everything) {
        Body held = bodies.get(OWN + body);
        Form used = forms.get(OWN + form);
        double attack = held.damage() * used.attack().damage().stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        assertClose(attacks, attack * 20 / used.attack().interval(), body + " with attacks alone");
        double gain = used.attack().light() * (used.melee() ? held.meleeLight() : 1);
        double skillTakes = used.skill().charge() + (used.melee() ? THRUST : 0);
        assertClose(everything, HitRules.cycle(attack, used.attack().interval(), gain, held.damage() * used.skill().damage(), used.skill().cost(), skillTakes),
            body + " with skills");
    }

    private static void assertClose(double wanted, double is, String what) {
        assertTrue(Math.abs(is - wanted) <= wanted * TOLERANCE, what + " does " + is + " instead of " + wanted);
    }

    private static JsonObject language(String name) throws IOException {
        return JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/dustandash/lang/" + name + ".json"))).getAsJsonObject();
    }
}
