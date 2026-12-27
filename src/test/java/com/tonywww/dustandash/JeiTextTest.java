package com.tonywww.dustandash;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** The few texts on JEI's pages are there in both languages, and no language has one that no page uses. */
class JeiTextTest {
    private static final String PREFIX = "jei.dustandash.";
    /** A key is written out, or it is the name of a note. */
    private static final Pattern USED = Pattern.compile("\"" + Pattern.quote(PREFIX) + "(\\w+)\"|\\bnote\\(\"(\\w+)\"\\)");
    private static final Pattern ENTRY = Pattern.compile("^\\s*\"" + Pattern.quote(PREFIX) + "(\\w+)\"\\s*:\\s*\"(.*)\",?$");

    @Test
    void languagesHaveTheTexts() throws IOException {
        Path root = ArchitectureCheck.findRoot(Path.of(""));
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(root.resolve("src/main/java/com/tonywww/dustandash/compat/jei"))) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                Matcher key = USED.matcher(String.join("\n", ArchitectureCheck.readLines(file)));
                while (key.find()) {
                    used.add(key.group(1) != null ? key.group(1) : key.group(2));
                }
            }
        }
        assertFalse(used.isEmpty(), "No page has a text");
        for (String language : List.of("en_us", "zh_cn")) {
            Set<String> written = new TreeSet<>();
            for (String line : ArchitectureCheck.readLines(root.resolve("src/main/resources/assets/dustandash/lang/" + language + ".json"))) {
                Matcher entry = ENTRY.matcher(line);
                if (entry.matches() && !entry.group(2).isBlank()) {
                    written.add(entry.group(1));
                }
            }
            assertEquals(used, written, language);
        }
    }
}
