package com.tonywww.dustandash;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The animated textures. Such a picture holds its frames below each other, and a file next to it, {@code <picture>.png.mcmeta},
 * says how to play them. When the two do not match, the game drops frames or shows the missing texture, and only its log tells.
 */
class AnimatedTextureTest {
    private static final Path TEXTURES = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash/textures");
    private static final String META = ".mcmeta";

    @TestFactory
    Stream<DynamicTest> stripHoldsTheFramesThatArePlayed() throws IOException {
        List<Path> metas;
        try (Stream<Path> files = Files.walk(TEXTURES)) {
            metas = files.filter(file -> file.toString().endsWith(".png" + META)).sorted().toList();
        }
        assertFalse(metas.isEmpty(), "no animated textures in " + TEXTURES);
        return metas.stream().map(meta -> {
            String name = meta.getFileName().toString().replace(META, "");
            return DynamicTest.dynamicTest(name, () -> checkStrip(meta.resolveSibling(name)));
        });
    }

    private static void checkStrip(Path file) throws IOException {
        assertTrue(Files.isRegularFile(file), "nothing to play");
        BufferedImage strip = ImageIO.read(file.toFile());
        BufferedImage frame = frame(file);
        assertEquals(frame.getWidth(), strip.getWidth(), "frames lie below each other");
        assertEquals(0, strip.getHeight() % frame.getHeight(), "part of a frame is left over");
        int count = strip.getHeight() / frame.getHeight();
        assertTrue(count > 1, "one frame is no animation");

        JsonObject animation = animation(file);
        if (!animation.has("frames")) return;
        Set<Integer> played = new TreeSet<>();
        for (JsonElement entry : animation.getAsJsonArray("frames")) {
            played.add(entry.isJsonObject() ? entry.getAsJsonObject().get("index").getAsInt() : entry.getAsInt());
        }
        assertEquals(new TreeSet<>(IntStream.range(0, count).boxed().toList()), played, "frames that are there and frames that are played");
    }

    /** What the game shows of a picture at a time: its first frame, or all of it when it is not animated. */
    static BufferedImage frame(Path file) throws IOException {
        BufferedImage picture = ImageIO.read(file.toFile());
        if (!isAnimated(file)) return picture;
        // Without a size the game takes the largest square.
        JsonObject animation = animation(file);
        int square = Math.min(picture.getWidth(), picture.getHeight());
        boolean sized = animation.has("width") || animation.has("height");
        int width = animation.has("width") ? animation.get("width").getAsInt() : sized ? picture.getWidth() : square;
        int height = animation.has("height") ? animation.get("height").getAsInt() : sized ? picture.getHeight() : square;
        return picture.getSubimage(0, 0, width, height);
    }

    static boolean isAnimated(Path file) {
        return Files.exists(meta(file));
    }

    private static JsonObject animation(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(meta(file))).getAsJsonObject().getAsJsonObject("animation");
    }

    private static Path meta(Path file) {
        return file.resolveSibling(file.getFileName() + META);
    }
}
