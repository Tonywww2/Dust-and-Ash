package com.tonywww.dustandash;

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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flat icons of the items. The game does not complain when an item borrows the icon of another one. */
class ItemIconTest {
    private static final Path ASSETS = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash");
    private static final String OWN = "dustandash:";
    /** Icons drawn at twice the resolution of the game: two flowers by design, two tools that were not redrawn. */
    private static final Set<String> THIRTY_TWO_PIXELS = Set.of("item/soul_of_light", "item/pure_darkness",
            "item/iron_vacuum", "item/titanium_alloy_pickaxe");

    @Test
    void everyItemHasItsOwnIcon() throws IOException {
        Map<String, String> owners = new TreeMap<>();
        icons().forEach((item, icon) -> {
            String other = owners.put(icon, item);
            assertTrue(other == null, item + " and " + other + " both use " + icon);
        });
        assertFalse(owners.isEmpty(), "no icons in " + ASSETS);
    }

    /** Icons are drawn at the resolution of the game, 16 x 16, except the ones listed above. None is animated. */
    @Test
    void iconsHaveTheResolutionOfTheGame() throws IOException {
        for (Map.Entry<String, String> icon : icons().entrySet()) {
            Path file = ASSETS.resolve("textures/" + icon.getValue() + ".png");
            assertTrue(Files.isRegularFile(file), icon.getKey() + " needs " + file);
            BufferedImage picture = ImageIO.read(file.toFile());
            String size = THIRTY_TWO_PIXELS.contains(icon.getValue()) ? "32x32" : "16x16";
            assertEquals(size, picture.getWidth() + "x" + picture.getHeight(), file.toString());
        }
    }

    /** Item to picture, for the items that show one picture of the mod. */
    private static Map<String, String> icons() throws IOException {
        List<Path> models;
        try (Stream<Path> files = Files.list(ASSETS.resolve("models/item"))) {
            models = files.filter(file -> file.toString().endsWith(".json")).sorted().toList();
        }
        Map<String, String> icons = new TreeMap<>();
        for (Path model : models) {
            JsonObject json = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
            if (!json.has("textures") || !json.getAsJsonObject("textures").has("layer0")) continue;
            String icon = json.getAsJsonObject("textures").get("layer0").getAsString();
            if (icon.startsWith(OWN)) icons.put(model.getFileName().toString().replace(".json", ""), icon.substring(OWN.length()));
        }
        return icons;
    }
}
