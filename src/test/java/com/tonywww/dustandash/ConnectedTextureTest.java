package com.tonywww.dustandash;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The connected textures that the mod Athena reads from the block states. Without Athena the game ignores them silently. */
class ConnectedTextureTest {
    private static final Path ASSETS = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash");
    private static final String OWN = "dustandash:";
    private static final Set<String> FIVE = Set.of("particle", "vertical", "horizontal", "center", "empty");
    private static final Set<String> SIDES = Set.of("default", "up", "down", "north", "south", "west", "east");

    /** Athena shows its model in every state of the block and does not turn it, so a block that turns or changes loses that. */
    @Test
    void onlyBlocksWithOneModelConnect() throws IOException {
        for (Map.Entry<String, JsonObject> block : connected().entrySet()) {
            JsonObject variants = block.getValue().getAsJsonObject("variants");
            assertEquals(Set.of(""), variants.keySet(), block.getKey());
            assertEquals(Set.of("model"), variants.getAsJsonObject("").keySet(), block.getKey());
            assertEquals("athena:ctm", block.getValue().get("athena:loader").getAsString(), block.getKey());
        }
    }

    @Test
    void blocksConnectToBlocksThatExist() throws IOException {
        for (Map.Entry<String, JsonObject> block : connected().entrySet()) {
            JsonObject rule = block.getValue().getAsJsonObject("connect_to");
            if (rule.get("type").getAsString().equals("sameBlock")) continue;
            Set<String> others = new TreeSet<>();
            for (JsonElement condition : rule.getAsJsonArray("conditions")) others.add(condition.getAsJsonObject().get("block").getAsString());
            assertTrue(others.contains(OWN + block.getKey()), block.getKey() + " does not connect to itself");
            for (String other : others) {
                assertTrue(Files.isRegularFile(ASSETS.resolve("blockstates/" + other.replace(OWN, "") + ".json")), block.getKey() + " connects to " + other);
            }
        }
    }

    @Test
    void everyConnectedTextureIsThereAndUsed() throws IOException {
        Set<String> unused = new TreeSet<>();
        Path folder = ASSETS.resolve("textures/block/ctm");
        try (Stream<Path> files = Files.walk(folder)) {
            files.filter(Files::isRegularFile).forEach(file -> unused.add("block/ctm/" + folder.relativize(file).toString().replace('\\', '/').replace(".png", "")));
        }
        for (Map.Entry<String, JsonObject> set : sets().entrySet()) {
            for (String part : FIVE) {
                String texture = name(set.getValue(), part);
                BufferedImage picture = read(texture);
                assertEquals("16x16", picture.getWidth() + "x" + picture.getHeight(), set.getKey() + ": " + texture);
                unused.remove(texture);
            }
        }
        assertEquals(Set.of(), unused, "no block uses these textures");
    }

    /** A face is put together from the quarters of the five textures, so along the middle those that can meet have to be equal. */
    @Test
    void theQuartersOfAFaceFitTogether() throws IOException {
        for (Map.Entry<String, JsonObject> set : sets().entrySet()) {
            for (List<String> above : List.of(List.of("particle", "horizontal"), List.of("empty", "vertical"), List.of("empty", "center"))) {
                assertMiddleEquals(set.getKey(), set.getValue(), above.get(0), above.get(1), true);
            }
            for (List<String> beside : List.of(List.of("particle", "vertical"), List.of("empty", "horizontal"), List.of("empty", "center"))) {
                assertMiddleEquals(set.getKey(), set.getValue(), beside.get(0), beside.get(1), false);
            }
        }
    }

    private static void assertMiddleEquals(String block, JsonObject set, String first, String second, boolean columns) throws IOException {
        BufferedImage one = read(name(set, first));
        BufferedImage two = read(name(set, second));
        for (int middle = 7; middle <= 8; middle++) {
            for (int i = 0; i < 16; i++) {
                int x = columns ? middle : i;
                int y = columns ? i : middle;
                for (int shift = 0; shift <= 16; shift += 8) {
                    int difference = Math.abs((one.getRGB(x, y) >> shift & 255) - (two.getRGB(x, y) >> shift & 255));
                    assertTrue(difference <= 1, block + ": " + first + " and " + second + " differ at " + x + ", " + y);
                }
            }
        }
    }

    /** The block states with connected textures, by the name of the block. */
    private static Map<String, JsonObject> connected() throws IOException {
        Map<String, JsonObject> connected = new TreeMap<>();
        try (Stream<Path> files = Files.list(ASSETS.resolve("blockstates"))) {
            for (Path file : files.toList()) {
                JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (json.has("athena:loader")) connected.put(file.getFileName().toString().replace(".json", ""), json);
            }
        }
        assertFalse(connected.isEmpty(), "no connected textures in " + ASSETS);
        return connected;
    }

    /** The sets of five textures: one for the whole block, or one for each side; then Athena for 1.20.1 needs a default. */
    private static Map<String, JsonObject> sets() throws IOException {
        Map<String, JsonObject> sets = new TreeMap<>();
        for (Map.Entry<String, JsonObject> block : connected().entrySet()) {
            JsonObject textures = block.getValue().getAsJsonObject("ctm_textures");
            if (textures.has("default")) {
                assertTrue(SIDES.containsAll(textures.keySet()), block.getKey() + ": " + textures.keySet());
                for (String side : textures.keySet()) sets.put(block.getKey() + " " + side, textures.getAsJsonObject(side));
            } else {
                sets.put(block.getKey(), textures);
            }
        }
        sets.forEach((name, set) -> assertEquals(FIVE, set.keySet(), name));
        return sets;
    }

    private static String name(JsonObject set, String part) {
        String texture = set.get(part).getAsString();
        assertTrue(texture.startsWith(OWN), texture);
        return texture.substring(OWN.length());
    }

    private static BufferedImage read(String texture) throws IOException {
        Path file = ASSETS.resolve("textures/" + texture + ".png");
        assertTrue(Files.isRegularFile(file), "missing " + file);
        return ImageIO.read(file.toFile());
    }
}
