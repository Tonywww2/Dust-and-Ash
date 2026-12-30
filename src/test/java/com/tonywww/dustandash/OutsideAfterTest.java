package com.tonywww.dustandash;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** With a shader pack the outside is only black until {@code OutsideAfter} draws it again, so it has to know of everything that shows it. */
class OutsideAfterTest {
    private static final Pattern SHOWN = Pattern.compile("\\bOutside\\.(type|icon)\\(");
    private static final Pattern HELD = Pattern.compile("\\bOutsideAfter\\.hold\\(");
    private static final Path MAIN = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main");

    @Test
    void whatShowsTheOutsideIsDrawnAgain() throws IOException {
        Set<String> shown = sourcesWith(SHOWN);
        assertTrue(shown.contains("ShapeRendering.java"), "Found only " + shown);
        assertEquals(shown, sourcesWith(HELD));
    }

    /**
     * Mods that make frames of their own copy the picture before the event for the end of the level, and others post the one for the camera
     * again in the middle of it. What is held by then would be lost, so no event may say where the level begins and ends.
     */
    @Test
    void theGameItselfSaysWhereTheLevelBeginsAndEnds() throws IOException {
        for (String call : List.of("levelBegins", "levelIsDone")) {
            assertEquals(Set.of("GameRendererMixin.java"), sourcesWith(Pattern.compile("\\bOutsideAfter\\." + call + "\\(")), call);
        }
        assertEquals(Set.of("OutsideAfter.java"), sourcesWith(Pattern.compile("\\bShaderPack\\.level\\(")));
        assertFalse(sourcesWith(Pattern.compile("\\baddListener\\(")).contains("OutsideAfter.java"));
        assertTrue(String.join("\n", ArchitectureCheck.readLines(MAIN.resolve("resources/dustandash.mixins.json"))).contains("\"GameRendererMixin\""));
    }

    /** Shader packs draw the level twice. What only the sun would see takes as long as what the player sees. */
    @Test
    void itIsNotDrawnForItsShadow() throws IOException {
        assertTrue(sourcesWith(Pattern.compile("showsOutside\\(shape\\.mode\\(\\)\\) && ShaderPack\\.drawsShadows\\(\\)")).contains("ShapeRendering.java"));
    }

    @Test
    void theShadersOfAllVersionsCanDrawItAlone() {
        for (String version : List.of("", "_26_1", "_26_4")) {
            Path shader = MAIN.resolve("resources/assets/dustandash/shaders/core/outside" + version + ".fsh");
            assertTrue(String.join("\n", ArchitectureCheck.readLines(shader)).contains("outsideOver("), shader::toString);
        }
    }

    private static Set<String> sourcesWith(Pattern call) throws IOException {
        try (Stream<Path> files = Files.walk(MAIN.resolve("java"))) {
            return files.filter(file -> file.toString().endsWith(".java"))
                .filter(file -> call.matcher(String.join("\n", ArchitectureCheck.readLines(file))).find())
                .map(file -> file.getFileName().toString()).collect(Collectors.toSet());
        }
    }
}
