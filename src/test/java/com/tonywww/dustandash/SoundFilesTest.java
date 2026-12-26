package com.tonywww.dustandash;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tonywww.dustandash.content.boss.rules.RiteState;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mod's sounds in {@code sounds.json}. The game only logs what is wrong with them, and plays nothing. */
class SoundFilesTest {
    private static final Path ROOT = ArchitectureCheck.findRoot(Path.of(""));
    private static final Path ASSETS = ROOT.resolve("src/main/resources/assets/dustandash");
    private static final String OWN = "dustandash:";
    private static final String LEGACY = "legacy.";

    @Test
    void everySoundHasRecordingsAndEveryRecordingIsUsed() throws IOException {
        Set<String> used = new TreeSet<>();
        JsonObject sounds = json("sounds.json");
        for (String name : sounds.keySet()) {
            if (name.startsWith(LEGACY)) continue;
            for (JsonElement sound : sounds.getAsJsonObject(name).getAsJsonArray("sounds")) {
                // Just the file: the client hands on the volume and pitch it reads here when it plays the vanilla sound instead.
                String file = sound.getAsString();
                assertTrue(file.startsWith(OWN), name + " plays " + file);
                assertTrue(used.add(file.substring(OWN.length())), file + " is used twice");
            }
        }
        assertFalse(used.isEmpty(), "no sounds in " + ASSETS);
        Path folder = ASSETS.resolve("sounds");
        try (Stream<Path> files = Files.walk(folder)) {
            Set<String> present = new TreeSet<>(files.filter(Files::isRegularFile)
                    .map(file -> folder.relativize(file).toString().replace('\\', '/').replaceFirst("\\.ogg$", "")).toList());
            assertEquals(present, used);
        }
    }

    /** The game plays only Ogg Vorbis, and a sound with two channels is as loud from far away as from close by. */
    @Test
    void recordingsAreVorbisWithOneChannel() throws IOException {
        try (Stream<Path> files = Files.walk(ASSETS.resolve("sounds"))) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                byte[] head = Files.readAllBytes(file);
                assertEquals("OggS", new String(head, 0, 4, StandardCharsets.ISO_8859_1), file.toString());
                assertEquals("\1vorbis", new String(head, 28, 7, StandardCharsets.ISO_8859_1), file.toString());
                assertEquals(1, head[39], "Channels of " + file);
            }
        }
    }

    /**
     * With {@code useLegacySounds} the client looks for {@code legacy.} and the name, and keeps the new sound if there is no such entry.
     * Where nothing was heard before, the entry is there and has no sounds.
     */
    @Test
    void everySoundHasTheVanillaOneItReplaces() throws IOException {
        JsonObject sounds = json("sounds.json");
        for (String name : sounds.keySet()) {
            if (name.startsWith(LEGACY)) {
                assertTrue(sounds.has(name.substring(LEGACY.length())), name + " replaces nothing");
                continue;
            }
            assertTrue(sounds.has(LEGACY + name), name + " has no vanilla sound");
            JsonObject legacy = sounds.getAsJsonObject(LEGACY + name);
            assertEquals(sounds.getAsJsonObject(name).get("subtitle"), legacy.get("subtitle"), "Subtitle of " + name);
            for (JsonElement sound : legacy.getAsJsonArray("sounds")) {
                assertEquals("event", sound.getAsJsonObject().get("type").getAsString(), name);
                assertTrue(sound.getAsJsonObject().get("name").getAsString().startsWith("minecraft:"), name);
            }
        }
    }

    /** These get louder until something happens, so they end when it does. */
    @Test
    void soundsThatLeadToSomethingAreAsLongAsItTakes() throws IOException {
        assertEquals(RiteState.JOINED - RiteState.JOINS, ticks("rite/begin"), 1, "The altar becomes one");
        assertEquals((RiteState.COMES - RiteState.RING_FORMS) * RiteState.BEAT, ticks("rite/ring"), 1, "The ring closes");
        assertTrue(ticks("rite/sign_4") < RiteState.TAKEN_BEATS * RiteState.BEAT / 2.0, "After the last sign it is quiet for some beats");
    }

    /** How long a recording is: the last page of the file says how many samples there are up to its end. */
    private static double ticks(String recording) throws IOException {
        ByteBuffer file = ByteBuffer.wrap(Files.readAllBytes(ASSETS.resolve("sounds/" + recording + ".ogg"))).order(ByteOrder.LITTLE_ENDIAN);
        int page = file.capacity() - 4;
        while (file.getInt(page) != file.getInt(0)) {
            page--;
        }
        return 20.0 * file.getLong(page + 6) / file.getInt(40);
    }

    @Test
    void everySoundHasSubtitles() throws IOException {
        JsonObject sounds = json("sounds.json");
        for (String language : List.of("lang/en_us.json", "lang/zh_cn.json")) {
            JsonObject texts = json(language);
            for (String name : sounds.keySet()) {
                String subtitle = sounds.getAsJsonObject(name).get("subtitle").getAsString();
                assertTrue(texts.has(subtitle), language + " has no " + subtitle);
            }
        }
    }

    /** Content plays its own sounds, so that the option can choose between them and the old ones. */
    @Test
    void contentUsesNoVanillaSounds() throws IOException {
        try (Stream<Path> files = Files.walk(ROOT.resolve("src/main/java/com/tonywww/dustandash/content"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                assertFalse(Files.readString(file).contains("SoundEvents"), file + " plays a vanilla sound");
            }
        }
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
    }
}
