package com.tonywww.dustandash;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Texts leave a place for {@code OutsideWord} and do not write the word themselves, or the outside would not be seen behind it. */
class OutsideWordTest {
    private static final String WORD = "dustandash.outside";
    /** For whoever asks for a name or message by its key, and so cannot get more than the plain text. */
    private static final Set<String> PLAIN = Set.of(WORD, "item.dustandash.outside_rift", "entity.dustandash.outside", "death.attack.outside",
        "death.attack.outside.player");
    private static final Pattern ENTRY = Pattern.compile("^\\s*\"([^\"]+)\": \"(.*)\",?$");

    @Test
    void textsLeaveAPlaceForTheWord() throws IOException {
        Path assets = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash");
        for (String language : List.of("en_us", "zh_cn")) {
            Map<String, String> texts = new LinkedHashMap<>();
            read(assets.resolve("lang/" + language + ".json"), "", texts);
            String word = texts.get(WORD);
            try (Stream<Path> files = Files.walk(assets.resolve("patchouli_books/dustandash_guide_book/" + language))) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    read(file, file.getFileName() + ":", texts);
                }
            }
            // The name of an entry in a book can only be plain. The list shows the name of the item over it.
            texts.remove("outside_rift.json:name");
            Set<String> written = new TreeSet<>();
            texts.forEach((key, text) -> {
                if (text.contains(word)) {
                    written.add(key);
                }
            });
            assertEquals(PLAIN, written, language);
        }
    }

    /** A page may have the same key as another. */
    private static void read(Path file, String prefix, Map<String, String> texts) {
        for (String line : ArchitectureCheck.readLines(file)) {
            Matcher entry = ENTRY.matcher(line);
            if (entry.matches()) {
                texts.merge(prefix + entry.group(1), entry.group(2), String::concat);
            }
        }
    }
}
