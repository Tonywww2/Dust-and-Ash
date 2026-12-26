package com.tonywww.dustandash;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The guide book in {@code src/main/resources}: Patchouli itself only logs a broken page, or shows the error to whoever
 * opens it. This test reads the shared files, so its result is the same for every version.
 */
class GuideBookTest {
    private static final String ASSETS = "src/main/resources/assets/dustandash/";
    private static final String BOOK = ASSETS + "patchouli_books/dustandash_guide_book/";
    private static final List<String> DATA = List.of("src/generated/resources/data/", "src/main/resources/data/");
    private static final String FIRST_LANGUAGE = "en_us";
    private static final List<String> LANGUAGES = List.of(FIRST_LANGUAGE, "zh_cn");
    /** What stands at the end of a recipe's type for the page type that shows it. */
    private static final Map<String, List<String>> RECIPE_PAGES = Map.of(
        "patchouli:crafting", List.of("crafting_shaped", "crafting_shapeless"),
        "patchouli:smelting", List.of("smelting"),
        "patchouli:blasting", List.of("blasting"));
    private static final Pattern COMMAND = Pattern.compile("\\$\\(([^)]*)\\)");
    /** Colours too pale for the paper, and styles that cover or change the letters. */
    private static final Pattern UNREADABLE = Pattern.compile("§[67abefkm]");

    private static Path root;
    /** The files of each language by their path below it. */
    private static final Map<String, Map<String, Map<?, ?>>> BOOKS = new LinkedHashMap<>();

    @BeforeAll
    static void read() {
        root = ArchitectureCheck.findRoot(Path.of(""));
        for (String language : LANGUAGES) {
            Map<String, Map<?, ?>> files = new TreeMap<>();
            Path folder = root.resolve(BOOK + language);
            try (Stream<Path> paths = Files.walk(folder)) {
                for (Path path : paths.filter(file -> file.toString().endsWith(".json")).toList()) {
                    files.put(folder.relativize(path).toString().replace('\\', '/'), json(path));
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            BOOKS.put(language, files);
        }
    }

    /** Every language has the same categories and entries, and their pages show the same things in the same order. */
    @Test
    void languagesHaveTheSamePages() {
        Map<String, Map<?, ?>> first = BOOKS.get(FIRST_LANGUAGE);
        assertTrue(first.size() > 1, "No guide book in " + BOOK);
        BOOKS.forEach((language, files) -> {
            assertEquals(first.keySet(), files.keySet(), "Files of " + language);
            files.forEach((name, file) -> assertEquals(withoutTexts(first.get(name)), withoutTexts(file), language + "/" + name));
        });
    }

    /** Every category, link, recipe, item, tag and picture that the book names exists. */
    @Test
    void namesLeadSomewhere() {
        List<String> failures = new ArrayList<>();
        forEachPart((place, key, value) -> {
            String missing = switch (key) {
                case "category" -> missing(BOOK + place.language() + "/categories/" + pathOf(value) + ".json");
                case "icon", "item" -> missingItem(place.language(), value);
                case "recipe", "recipe2" -> missingRecipe(place.pageType(), value);
                case "images" -> missing(ASSETS + pathOf(value));
                case "text" -> missingLinks(place.language(), value);
                default -> null;
            };
            if (missing != null) {
                failures.add(place + ": " + missing);
            }
        });
        assertNone(failures);
    }

    /** A recipe page without a title is headed by the names of what it makes, with the colours they have in the inventory. */
    @Test
    void recipeHeadingsAreReadable() {
        List<String> failures = new ArrayList<>();
        forEachPart((place, key, value) -> {
            if (!place.titled() && Set.of("recipe", "recipe2").contains(key)) {
                String heading = nameOf(place.language(), resultOf(value));
                if (UNREADABLE.matcher(heading).find()) {
                    failures.add(place + ": the page needs a title instead of " + heading);
                }
            }
        });
        assertNone(failures);
    }

    /** Links end with {@code $(/l)}, other styles with {@code $()}, and neither goes on into the next line. */
    @Test
    void markupIsClosed() {
        List<String> failures = new ArrayList<>();
        forEachPart((place, key, value) -> {
            String open = null;
            Matcher command = COMMAND.matcher(value);
            while (command.find()) {
                String name = command.group(1);
                boolean closes = name.isEmpty() || name.equals("/l");
                if (closes ? open == null || open.startsWith("l:") != name.equals("/l") : open != null) {
                    failures.add(place + ": $(" + name + ") after " + (open == null ? "plain text" : "$(" + open + ")"));
                }
                open = closes || name.startsWith("br") ? null : name;
            }
            if (open != null) {
                failures.add(place + ": $(" + open + ") is not closed");
            }
        });
        assertNone(failures);
    }

    /**
     * In the book that pure darkness has eaten through: the script that adds the black pages and the class that marks the way to them know the
     * same entries, and each page has something to say.
     */
    @Test
    void blackPagesHaveTheirPlaces() {
        List<String> hosts = names("src/main/java/com/tonywww/dustandash/compat/patchouli/ChapterBook.java", "HOSTS = List.of(");
        assertEquals(hosts, names("gradle/unwritten-book.gradle.kts", "hosts = listOf("), "Entries with black pages");
        Set<String> pages = new TreeSet<>();
        for (int leaf = 1; leaf <= hosts.size(); leaf++) {
            pages.addAll(List.of("where" + leaf, "verse" + leaf, "verse" + leaf + ".title", "doing" + leaf, "doing" + leaf + ".title"));
        }
        Map<?, ?> chapter = json(root.resolve(ASSETS + "patchouli_books/unwritten_book/" + FIRST_LANGUAGE + "/entries/beginning/unwritten.json"));
        for (Object page : (List<?>) chapter.get("pages")) {
            String name = ((Map<?, ?>) page).get("page").toString();
            if (!Set.of("sign", "end").contains(name)) {
                pages.add(name);
            }
        }
        for (String language : LANGUAGES) {
            hosts.forEach(host -> assertTrue(BOOKS.get(language).containsKey("entries/" + host + ".json"), language + " has no " + host));
            Map<?, ?> texts = json(root.resolve(ASSETS + "lang/" + language + ".json"));
            pages.forEach(page -> assertTrue(texts.containsKey("dustandash.unwritten." + page), language + " has no text for " + page));
        }
    }

    /** What stands in quotes between {@code start} and the next bracket. */
    private static List<String> names(String file, String start) {
        String text = String.join(" ", ArchitectureCheck.readLines(root.resolve(file)));
        int from = text.indexOf(start);
        assertTrue(from >= 0, file + " has no " + start);
        return Pattern.compile("\"([^\"]*)\"").matcher(text.substring(from, text.indexOf(')', from))).results().map(found -> found.group(1)).toList();
    }

    private static void assertNone(List<String> failures) {
        assertTrue(failures.isEmpty(), failures.size() + " problems in the guide book:\n" + String.join("\n", failures));
    }

    // ---- what is looked up -------------------------------------------------------------------------------------------

    private static String pathOf(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static String missing(String file) {
        return Files.isRegularFile(root.resolve(file)) ? null : "there is no " + file;
    }

    /** An item of the mod has a name; those of the game are not checked. */
    private static String missingItem(String language, String item) {
        if (item.startsWith("tag:")) {
            String[] tag = item.split(":");
            return DATA.stream().allMatch(data -> missing(data + tag[1] + "/tags/items/" + tag[2] + ".json") != null) ? "there is no tag " + item : null;
        }
        return !item.startsWith("dustandash:") || !nameOf(language, item).isEmpty() ? null : "there is no item " + item;
    }

    /** The name with its format codes, or an empty one for items that the mod does not name. */
    private static String nameOf(String language, String item) {
        Map<?, ?> names = json(root.resolve(ASSETS + "lang/" + language + ".json"));
        String name = item.replace(':', '.');
        return Stream.of("item.", "block.").map(kind -> names.get(kind + name)).filter(String.class::isInstance).map(String.class::cast).findFirst().orElse("");
    }

    private static String missingRecipe(String pageType, String recipe) {
        Map<?, ?> content = recipe(recipe);
        if (content.isEmpty()) {
            return "there is no recipe " + recipe;
        }
        String type = pathOf(content.get("type").toString());
        return RECIPE_PAGES.getOrDefault(pageType, List.of()).contains(type) ? null : "a page " + pageType + " cannot show " + recipe + " of type " + type;
    }

    private static String resultOf(String recipe) {
        Object result = recipe(recipe).get("result");
        return String.valueOf(result instanceof Map<?, ?> stack ? stack.get("item") : result);
    }

    /** The recipe's file, or nothing if there is none. */
    private static Map<?, ?> recipe(String id) {
        return DATA.stream().map(data -> root.resolve(data + "dustandash/recipes/" + pathOf(id) + ".json")).filter(Files::isRegularFile)
            .<Map<?, ?>>map(GuideBookTest::json).findFirst().orElse(Map.of());
    }

    private static String missingLinks(String language, String text) {
        Set<String> missing = new TreeSet<>();
        Matcher command = COMMAND.matcher(text);
        while (command.find()) {
            String link = command.group(1);
            if (link.startsWith("l:") && !BOOKS.get(language).containsKey("entries/" + link.substring(2) + ".json")) {
                missing.add(link.substring(2));
            }
        }
        return missing.isEmpty() ? null : "there are no entries " + missing;
    }

    // ---- the files ---------------------------------------------------------------------------------------------------

    /** Where a text or name stands; {@code page} counts from 0 and is -1 outside the pages. */
    private record Place(String language, String file, int page, String pageType, boolean titled) {
        @Override
        public String toString() {
            return language + "/" + file + (page < 0 ? "" : ", page " + page);
        }
    }

    @FunctionalInterface
    private interface Visitor {
        void visit(Place place, String key, String value);
    }

    private static void forEachPart(Visitor visitor) {
        BOOKS.forEach((language, files) -> files.forEach((name, file) -> {
            visit(new Place(language, name, -1, "", false), file, visitor);
            List<?> pages = file.get("pages") instanceof List<?> list ? list : List.of();
            for (int index = 0; index < pages.size(); index++) {
                Map<?, ?> page = (Map<?, ?>) pages.get(index);
                visit(new Place(language, name, index, String.valueOf(page.get("type")), page.containsKey("title")), page, visitor);
            }
        }));
    }

    /** An item may also stand in an object of its own, and pictures stand in a list. */
    private static void visit(Place place, Map<?, ?> object, Visitor visitor) {
        object.forEach((key, value) -> {
            if (value instanceof String text) {
                visitor.visit(place, key.toString(), text);
            } else if (value instanceof Map<?, ?> inner) {
                visit(place, inner, visitor);
            } else if (key.equals("images")) {
                ((List<?>) value).forEach(image -> visitor.visit(place, "images", image.toString()));
            }
        });
    }

    private static Object withoutTexts(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(GuideBookTest::withoutTexts).toList();
        }
        if (!(value instanceof Map<?, ?> object)) {
            return value;
        }
        Map<Object, Object> rest = new LinkedHashMap<>();
        object.forEach((key, inner) -> rest.put(key, Set.of("name", "description", "title", "text").contains(key.toString()) ? "" : withoutTexts(inner)));
        return rest;
    }

    private static Map<?, ?> json(Path file) {
        return (Map<?, ?>) new Json(file, String.join("\n", ArchitectureCheck.readLines(file))).document();
    }

    /** Reads JSON without a library, because not every version's test has one: objects, lists, strings and plain words. */
    private static final class Json {
        private final Path file;
        private final String text;
        private int position;

        private Json(Path file, String text) {
            this.file = file;
            this.text = text;
        }

        private Object document() {
            Object value = value();
            if (next() != 0) {
                throw error("the end");
            }
            return value;
        }

        /** The next character that is no space, or 0 at the end. */
        private char next() {
            while (position < text.length() && Character.isWhitespace(text.charAt(position))) {
                position++;
            }
            return position < text.length() ? text.charAt(position) : 0;
        }

        private boolean take(char expected) {
            if (next() != expected) {
                return false;
            }
            position++;
            return true;
        }

        private void need(char expected) {
            if (!take(expected)) {
                throw error("'" + expected + "'");
            }
        }

        private IllegalStateException error(String expected) {
            return new IllegalStateException(file + ": expected " + expected + " at character " + position);
        }

        private Object value() {
            return switch (next()) {
                case '{' -> object();
                case '[' -> list();
                case '"' -> string();
                default -> word();
            };
        }

        private Map<String, Object> object() {
            Map<String, Object> result = new LinkedHashMap<>();
            need('{');
            if (!take('}')) {
                do {
                    next();
                    String key = string();
                    need(':');
                    if (result.put(key, value()) != null) {
                        throw error("no second \"" + key + "\"");
                    }
                } while (take(','));
                need('}');
            }
            return result;
        }

        private List<Object> list() {
            List<Object> result = new ArrayList<>();
            need('[');
            if (!take(']')) {
                do {
                    result.add(value());
                } while (take(','));
                need(']');
            }
            return result;
        }

        /** Escapes stay as they are; nothing here depends on them. */
        private String string() {
            need('"');
            int start = position;
            while (position < text.length() && text.charAt(position) != '"') {
                position += text.charAt(position) == '\\' ? 2 : 1;
            }
            String result = text.substring(start, Math.min(position, text.length()));
            need('"');
            return result;
        }

        private String word() {
            int start = position;
            while (position < text.length() && "+-.".indexOf(text.charAt(position)) >= 0 || position < text.length() && Character.isLetterOrDigit(text.charAt(position))) {
                position++;
            }
            if (start == position) {
                throw error("a value");
            }
            return text.substring(start, position);
        }
    }
}
