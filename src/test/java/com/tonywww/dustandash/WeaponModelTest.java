package com.tonywww.dustandash;

import com.google.gson.JsonArray;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The modelled weapons: four item models and the models that GeckoLib draws and animates. The game loads a wrong file
 * without a word and draws it badly, so this test reads the files themselves. Lengths are in pixels, 16 to a block.
 */
class WeaponModelTest {
    private static final Path ASSETS = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash");
    private static final List<String> ITEM_MODELS = List.of("titanium_alloy_sword", "titanium_alloy_great_sword", "sunburn_mega_sword",
        "rotten_blade");
    private static final List<String> GECKOLIB_MODELS = List.of("gale_otaijutsu", "lord_of_blood", "white_lightning",
        "ash_steel_illumiarm", "titanium_illumiarm", "ash_steel_melee_illumiarm", "titanium_melee_illumiarm");
    /** The model of the items that share one and only have a picture of their own. */
    private static final Map<String, String> SHARED_MODELS = Map.of("ash_steel_illumiarm", "illumiarm", "titanium_illumiarm", "illumiarm",
        "ash_steel_melee_illumiarm", "illumiarm_melee", "titanium_melee_illumiarm", "illumiarm_melee");
    /** The slot reaches this far from its middle. */
    private static final double SLOT = 8;
    /** A spark or a drop of blood may fly this much further; the weapon itself may not. */
    private static final double SPARKS = 2.2;
    /** GeckoLib draws a model this much higher, so that it does not share a plane with the ground. */
    private static final double GECKOLIB_RISE = 0.16;
    /** Parts may be this much larger or smaller than their pixels, so that two faces do not fight for the same place. */
    private static final double INFLATION = 0.2;
    private static final double[] NOTHING = {0, 0, 0};
    private static final double[] FULL_SIZE = {1, 1, 1};

    /** A cube in the space of the item, whose middle is 0; the turns are in the order in which they apply. */
    private record Cube(String name, double[] from, double[] to, List<Turn> turns, Map<String, double[]> faces) {
    }

    /** Scales, then turns about x, then y, then z, then moves, as GeckoLib does it; an item model only turns a part about one axis. */
    private record Turn(double[] degrees, double[] pivot, double[] scale, double[] move) {
        double[] apply(double[] point) {
            double[] result = new double[3];
            for (int axis = 0; axis < 3; axis++) result[axis] = (point[axis] - pivot[axis]) * scale[axis];
            for (int axis = 0; axis < 3; axis++) result = rotate(result, axis, degrees[axis]);
            for (int axis = 0; axis < 3; axis++) result[axis] += pivot[axis] + move[axis];
            return result;
        }
    }

    /**
     * From 26.1 on the game cuts off what a GeckoLib weapon draws outside its slot, and an icon that covers its neighbours is no
     * better. A slot plays the loop that belongs to the state of the weapon, so that every tick of it has to fit. Only an effect,
     * which is what the idle loop hides, may leave the slot a little.
     */
    @TestFactory
    Stream<DynamicTest> iconFitsIntoTheSlot() {
        return Stream.concat(ITEM_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> checkIcon(name, cubes(name), Set.of()))),
            GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> {
                Map<String, JsonObject> loops = animations(name, true);
                JsonObject idle = loops.get("animation." + model(name) + ".idle");
                Set<String> effects = new TreeSet<>(idle.keySet());
                effects.removeIf(bone -> !isHidden(idle, bone));
                for (Map.Entry<String, JsonObject> loop : loops.entrySet()) {
                    for (int tick = 0; tick <= Math.round(length(name, loop.getKey()) * 20); tick++) {
                        checkIcon(name, geckoLibCubes(name, loop.getValue(), tick / 20.0), effects);
                    }
                }
            })));
    }

    private static void checkIcon(String name, List<Cube> cubes, Set<String> effects) throws IOException {
        JsonObject gui = read("models/item/" + name + ".json").getAsJsonObject("display").getAsJsonObject("gui");
        double[] rotation = vector(gui, "rotation", 0);
        double[] translation = vector(gui, "translation", 0);
        double[] scale = vector(gui, "scale", 1);
        for (Cube cube : cubes) {
            double limit = effects.contains(cube.name) ? SLOT + SPARKS : SLOT;
            for (int corner = 0; corner < 8; corner++) {
                double[] point = new double[3];
                for (int axis = 0; axis < 3; axis++) point[axis] = (corner >> axis & 1) == 0 ? cube.from[axis] : cube.to[axis];
                for (Turn turn : cube.turns) point = turn.apply(point);
                for (int axis = 0; axis < 3; axis++) point[axis] *= scale[axis];
                for (int axis = 2; axis >= 0; axis--) point = rotate(point, axis, rotation[axis]);
                double x = point[0] + translation[0];
                double y = point[1] + translation[1];
                assertTrue(Math.abs(x) <= limit && Math.abs(y) <= limit, cube.name + " reaches " + x + ", " + y);
            }
        }
    }

    /** One pixel of the picture is one pixel of the model, on every face. */
    @TestFactory
    Stream<DynamicTest> picturesAreNotStretched() {
        return weapons(name -> {
            for (Cube cube : cubes(name)) {
                double[] size = {cube.to[0] - cube.from[0], cube.to[1] - cube.from[1], cube.to[2] - cube.from[2]};
                cube.faces.forEach((side, uv) -> {
                    double width = side.equals("east") || side.equals("west") ? size[2] : size[0];
                    double height = side.equals("up") || side.equals("down") ? size[2] : size[1];
                    assertEquals(width, uv[0], INFLATION, cube.name + " " + side + " width");
                    assertEquals(height, uv[1], INFLATION, cube.name + " " + side + " height");
                });
            }
        });
    }

    @TestFactory
    Stream<DynamicTest> pictureHasTheSizeTheModelExpects() {
        return weapons(name -> {
            double[] expected = vector(read("models/item/" + name + ".json"), "texture_size", 0);
            BufferedImage picture = AnimatedTextureTest.frame(ASSETS.resolve("textures/item/" + name + ".png"));
            assertEquals(expected[0], picture.getWidth(), "width");
            assertEquals(expected[1], picture.getHeight(), "height");
        });
    }

    /** An animation of a bone that the model does not have moves nothing. */
    @TestFactory
    Stream<DynamicTest> animationsMoveBonesOfTheModel() {
        return GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> {
            Set<String> bones = new TreeSet<>();
            for (JsonElement bone : bones(name)) bones.add(bone.getAsJsonObject().get("name").getAsString());
            JsonObject animations = read("animations/item/" + model(name) + ".animation.json").getAsJsonObject("animations");
            assertTrue(animations.has("animation." + model(name) + ".idle"), "no idle animation");
            for (String animation : animations.keySet()) {
                Set<String> unknown = new TreeSet<>(animations.getAsJsonObject(animation).getAsJsonObject("bones").keySet());
                unknown.removeAll(bones);
                assertTrue(unknown.isEmpty(), animation + " moves " + unknown);
            }
        }));
    }

    /**
     * What shines in the dark is a part of the picture; the versions of GeckoLib disagree about what else it would do. Neither can
     * have frames: with a glow, GeckoLib for 1.20.1 puts all frames of the picture on the model at once.
     */
    @TestFactory
    Stream<DynamicTest> glowBelongsToThePicture() {
        return GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> {
            Path pictureFile = ASSETS.resolve("textures/item/" + name + ".png");
            Path glowFile = ASSETS.resolve("textures/item/" + name + "_glowmask.png");
            assertFalse(AnimatedTextureTest.isAnimated(pictureFile) || AnimatedTextureTest.isAnimated(glowFile), "animated");
            BufferedImage picture = ImageIO.read(pictureFile.toFile());
            BufferedImage glow = ImageIO.read(glowFile.toFile());
            assertEquals(picture.getWidth(), glow.getWidth(), "width");
            assertEquals(picture.getHeight(), glow.getHeight(), "height");
            int glowing = 0;
            for (int x = 0; x < glow.getWidth(); x++) {
                for (int y = 0; y < glow.getHeight(); y++) {
                    if (glow.getRGB(x, y) >>> 24 == 0) continue;
                    assertEquals(Integer.toHexString(picture.getRGB(x, y)), Integer.toHexString(glow.getRGB(x, y)), "pixel " + x + ", " + y);
                    glowing++;
                }
            }
            assertTrue(glowing > 0, "nothing glows");
        }));
    }

    /** The light of an illumiarm takes the colours of its cores, so that its two pictures hold only shades of grey. */
    @TestFactory
    Stream<DynamicTest> lightHasNoColourOfItsOwn() {
        return SHARED_MODELS.entrySet().stream().map(item -> DynamicTest.dynamicTest(item.getKey(), () -> {
            BufferedImage picture = ImageIO.read(ASSETS.resolve("textures/item/" + item.getKey() + ".png").toFile());
            for (int layer = 1; layer <= 2; layer++) {
                BufferedImage light = ImageIO.read(ASSETS.resolve("textures/item/" + item.getValue() + "_light_" + layer + ".png").toFile());
                assertEquals(picture.getWidth(), light.getWidth(), "width");
                assertEquals(picture.getHeight(), light.getHeight(), "height");
                int lit = 0;
                for (int x = 0; x < light.getWidth(); x++) {
                    for (int y = 0; y < light.getHeight(); y++) {
                        int pixel = light.getRGB(x, y);
                        if (pixel >>> 24 == 0) continue;
                        assertTrue((pixel >> 16 & 255) == (pixel >> 8 & 255) && (pixel >> 8 & 255) == (pixel & 255), "pixel " + x + ", " + y);
                        lit++;
                    }
                }
                assertTrue(lit > 0, "layer " + layer + " is dark");
            }
        }));
    }

    /**
     * An action runs on top of a loop. From 26.1 on GeckoLib resets everything about a bone that an action names, so that the two
     * must not share one. Only an effect that every loop hides may appear in an action.
     */
    @TestFactory
    Stream<DynamicTest> actionsLeaveTheLoopsAlone() {
        return GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> {
            Map<String, JsonObject> loops = animations(name, true);
            animations(name, false).forEach((action, bones) -> {
                for (String bone : bones.keySet()) {
                    boolean effect = loops.values().stream().allMatch(loop -> isHidden(loop, bone));
                    boolean looped = loops.values().stream().anyMatch(loop -> loop.has(bone));
                    if (effect) assertTrue(bones.getAsJsonObject(bone).has("scale"), action + " does not show " + bone);
                    else assertTrue(!looped, action + " and a loop both move " + bone);
                }
            });
        }));
    }

    /** Otherwise the weapon jumps, or an effect stays, when the action is over. */
    @TestFactory
    Stream<DynamicTest> actionsPutEverythingBack() {
        return GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> animations(name, false).forEach((action, bones) -> {
            for (String bone : bones.keySet()) {
                JsonObject moves = bones.getAsJsonObject(bone);
                if (moves.has("scale") && isZero(last(moves, "scale", FULL_SIZE))) continue;
                assertArrayEquals(NOTHING, last(moves, "rotation", NOTHING), action + " leaves " + bone + " turned");
                assertArrayEquals(NOTHING, last(moves, "position", NOTHING), action + " leaves " + bone + " moved");
                assertArrayEquals(FULL_SIZE, last(moves, "scale", FULL_SIZE), action + " leaves " + bone + " scaled");
            }
        })));
    }

    /** A loop that ends in another pose than it begins with jerks each time around. */
    @TestFactory
    Stream<DynamicTest> loopsCloseUp() {
        return GECKOLIB_MODELS.stream().map(name -> DynamicTest.dynamicTest(name, () -> animations(name, true).forEach((loop, bones) -> {
            for (String bone : bones.keySet()) {
                JsonObject moves = bones.getAsJsonObject(bone);
                boolean seen = !isZero(first(moves, "scale", FULL_SIZE)) || !isZero(last(moves, "scale", FULL_SIZE));
                for (String channel : moves.keySet()) {
                    if (!seen && !channel.equals("scale")) continue;
                    double[] first = first(moves, channel, NOTHING);
                    double[] last = last(moves, channel, NOTHING);
                    for (int axis = 0; axis < 3; axis++) {
                        double jump = last[axis] - first[axis];
                        assertEquals(0, channel.equals("rotation") ? Math.IEEEremainder(jump, 360) : jump, 1e-6, loop + " " + bone + " " + channel);
                    }
                }
            }
        })));
    }

    private interface Check {
        void run(String name) throws IOException;
    }

    private static Stream<DynamicTest> weapons(Check check) {
        return Stream.concat(ITEM_MODELS.stream(), GECKOLIB_MODELS.stream()).map(name -> DynamicTest.dynamicTest(name, () -> check.run(name)));
    }

    private static List<Cube> cubes(String name) throws IOException {
        List<Cube> cubes = new ArrayList<>();
        if (ITEM_MODELS.contains(name)) {
            JsonObject model = read("models/item/" + name + ".json");
            double[] picture = vector(model, "texture_size", 0);
            for (JsonElement element : model.getAsJsonArray("elements")) cubes.add(itemCube(element.getAsJsonObject(), picture));
            return cubes;
        }
        return geckoLibCubes(name, animations(name, true).get("animation." + model(name) + ".idle"), 0);
    }

    /** The cubes that can be seen at a time of a loop, in seconds, in the pose that they have then. */
    private static List<Cube> geckoLibCubes(String name, JsonObject loop, double time) throws IOException {
        List<Cube> cubes = new ArrayList<>();
        JsonArray bones = bones(name);
        for (JsonElement element : bones) {
            JsonObject bone = element.getAsJsonObject();
            if (!bone.has("cubes") || isZero(at(loop, bone, "scale", FULL_SIZE, time))) continue;
            List<Turn> turns = boneTurns(bones, bone, loop, time);
            for (JsonElement cube : bone.getAsJsonArray("cubes")) cubes.add(geckoLibCube(bone, cube.getAsJsonObject(), turns));
        }
        return cubes;
    }

    /** An element of an item model; its coordinates count from the corner of the block. */
    private static Cube itemCube(JsonObject element, double[] picture) {
        double[] from = vector(element, "from", 0);
        double[] to = vector(element, "to", 0);
        List<Turn> turns = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            from[axis] -= 8;
            to[axis] -= 8;
        }
        if (element.has("rotation")) {
            JsonObject rotation = element.getAsJsonObject("rotation");
            double[] pivot = vector(rotation, "origin", 0);
            double[] degrees = new double[3];
            for (int axis = 0; axis < 3; axis++) pivot[axis] -= 8;
            degrees["xyz".indexOf(rotation.get("axis").getAsString())] = rotation.get("angle").getAsDouble();
            turns.add(new Turn(degrees, pivot, FULL_SIZE, NOTHING));
        }
        Map<String, double[]> faces = new TreeMap<>();
        for (Map.Entry<String, JsonElement> face : element.getAsJsonObject("faces").entrySet()) {
            JsonArray uv = face.getValue().getAsJsonObject().getAsJsonArray("uv");
            faces.put(face.getKey(), new double[]{
                Math.abs(uv.get(2).getAsDouble() - uv.get(0).getAsDouble()) * picture[0] / 16,
                Math.abs(uv.get(3).getAsDouble() - uv.get(1).getAsDouble()) * picture[1] / 16});
        }
        return new Cube(element.get("name").getAsString(), from, to, turns, faces);
    }

    /** A cube of a GeckoLib model; its files are mirrored along x. */
    private static Cube geckoLibCube(JsonObject bone, JsonObject cube, List<Turn> boneTurns) {
        double[] origin = vector(cube, "origin", 0);
        double[] size = vector(cube, "size", 0);
        double[] from = {-origin[0] - size[0], origin[1] + GECKOLIB_RISE, origin[2]};
        List<Turn> turns = new ArrayList<>();
        if (cube.has("rotation")) turns.add(mirroredTurn(cube, FULL_SIZE, NOTHING, NOTHING));
        turns.addAll(boneTurns);
        Map<String, double[]> faces = new TreeMap<>();
        for (Map.Entry<String, JsonElement> face : cube.getAsJsonObject("uv").entrySet()) {
            double[] uv = vector(face.getValue().getAsJsonObject(), "uv_size", 0);
            faces.put(face.getKey(), new double[]{Math.abs(uv[0]), Math.abs(uv[1])});
        }
        return new Cube(bone.get("name").getAsString(), from, new double[]{from[0] + size[0], from[1] + size[1], from[2] + size[2]}, turns, faces);
    }

    /** The turns of a bone and of the bones that carry it, innermost first. */
    private static List<Turn> boneTurns(JsonArray bones, JsonObject bone, JsonObject loop, double time) {
        List<Turn> turns = new ArrayList<>();
        turns.add(mirroredTurn(bone, at(loop, bone, "scale", FULL_SIZE, time), at(loop, bone, "rotation", NOTHING, time),
            at(loop, bone, "position", NOTHING, time)));
        if (bone.has("parent")) {
            for (JsonElement parent : bones) {
                if (parent.getAsJsonObject().get("name").equals(bone.get("parent"))) turns.addAll(boneTurns(bones, parent.getAsJsonObject(), loop, time));
            }
        }
        return turns;
    }

    private static Turn mirroredTurn(JsonObject part, double[] scale, double[] turn, double[] move) {
        double[] pivot = vector(part, "pivot", 0);
        double[] rotation = vector(part, "rotation", 0);
        return new Turn(new double[]{-rotation[0] - turn[0], -rotation[1] - turn[1], rotation[2] + turn[2]},
            new double[]{-pivot[0], pivot[1] + GECKOLIB_RISE, pivot[2]}, scale, new double[]{-move[0], move[1], move[2]});
    }

    /** What each loop, or each action, does with the bones that it names. */
    private static Map<String, JsonObject> animations(String name, boolean loops) throws IOException {
        JsonObject all = read("animations/item/" + model(name) + ".animation.json").getAsJsonObject("animations");
        Map<String, JsonObject> result = new TreeMap<>();
        for (String animation : all.keySet()) {
            JsonObject content = all.getAsJsonObject(animation);
            if (loops == (content.has("loop") && content.get("loop").getAsBoolean())) result.put(animation, content.getAsJsonObject("bones"));
        }
        assertTrue(!result.isEmpty(), "no " + (loops ? "loops" : "actions"));
        return result;
    }

    /** Whether the loop shrinks the bone to nothing all the time. */
    private static boolean isHidden(JsonObject loop, String bone) {
        JsonObject moves = loop.getAsJsonObject(bone);
        return moves != null && moves.has("scale")
            && moves.getAsJsonObject("scale").asMap().values().stream().allMatch(key -> isZero(vector(key.getAsJsonObject(), "vector", 1)));
    }

    /** Seconds until a loop starts over. */
    private static double length(String name, String loop) throws IOException {
        return read("animations/item/" + model(name) + ".animation.json").getAsJsonObject("animations").getAsJsonObject(loop).get("animation_length").getAsDouble();
    }

    /** Where a loop has a bone at a time, in seconds. All ways between two keys count as straight, which is near enough here. */
    private static double[] at(JsonObject loop, JsonObject bone, String channel, double[] missing, double time) {
        JsonObject moves = loop.getAsJsonObject(bone.get("name").getAsString());
        if (moves == null || !moves.has(channel)) return missing;
        TreeMap<Double, JsonObject> keys = keys(moves, channel);
        Map.Entry<Double, JsonObject> before = keys.floorEntry(time);
        Map.Entry<Double, JsonObject> after = keys.ceilingEntry(time);
        if (before == null) before = after;
        if (after == null) after = before;
        double[] from = vector(before.getValue(), "vector", 0);
        double[] to = vector(after.getValue(), "vector", 0);
        if (before.getKey().equals(after.getKey())) return from;
        double part = (time - before.getKey()) / (after.getKey() - before.getKey());
        for (int axis = 0; axis < 3; axis++) from[axis] += (to[axis] - from[axis]) * part;
        return from;
    }

    private static double[] first(JsonObject moves, String channel, double[] missing) {
        return key(moves, channel, missing, false);
    }

    private static double[] last(JsonObject moves, String channel, double[] missing) {
        return key(moves, channel, missing, true);
    }

    private static double[] key(JsonObject moves, String channel, double[] missing, boolean last) {
        if (!moves.has(channel)) return missing;
        TreeMap<Double, JsonObject> keys = keys(moves, channel);
        return vector((last ? keys.lastEntry() : keys.firstEntry()).getValue(), "vector", 0);
    }

    private static TreeMap<Double, JsonObject> keys(JsonObject moves, String channel) {
        TreeMap<Double, JsonObject> keys = new TreeMap<>();
        moves.getAsJsonObject(channel).entrySet().forEach(key -> keys.put(Double.valueOf(key.getKey()), key.getValue().getAsJsonObject()));
        return keys;
    }

    private static boolean isZero(double[] vector) {
        return vector[0] == 0 && vector[1] == 0 && vector[2] == 0;
    }

    private static String model(String name) {
        return SHARED_MODELS.getOrDefault(name, name);
    }

    private static JsonArray bones(String name) throws IOException {
        return read("geo/item/" + model(name) + ".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
    }

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
    }

    private static double[] vector(JsonObject object, String key, double missing) {
        double[] result = {missing, missing, missing};
        if (object.has(key)) {
            JsonArray values = object.getAsJsonArray(key);
            for (int i = 0; i < values.size(); i++) result[i] = values.get(i).getAsDouble();
        }
        return result;
    }

    private static double[] rotate(double[] point, int axis, double degrees) {
        double sin = Math.sin(Math.toRadians(degrees));
        double cos = Math.cos(Math.toRadians(degrees));
        int a = (axis + 1) % 3;
        int b = (axis + 2) % 3;
        double[] result = point.clone();
        result[a] = point[a] * cos - point[b] * sin;
        result[b] = point[a] * sin + point[b] * cos;
        return result;
    }
}
