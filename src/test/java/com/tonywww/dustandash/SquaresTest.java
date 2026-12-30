package com.tonywww.dustandash;

import com.tonywww.dustandash.platform.client.Squares;
import com.tonywww.dustandash.platform.client.Squares.Rectangle;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquaresTest {
    private static final int WIDE = 16;

    @Test
    void rectanglesCoverTheSameSquaresOnce() {
        Random random = new Random(7);
        for (int round = 0; round < 200; round++) {
            boolean[] squares = new boolean[WIDE * WIDE];
            double chance = random.nextDouble();
            for (int i = 0; i < squares.length; i++) {
                squares[i] = random.nextDouble() < chance;
            }
            boolean[] covered = new boolean[squares.length];
            for (Rectangle piece : Squares.joined(squares, WIDE)) {
                for (int row = piece.north(); row < piece.south(); row++) {
                    for (int column = piece.west(); column < piece.east(); column++) {
                        assertFalse(covered[row * WIDE + column], "Covered twice");
                        covered[row * WIDE + column] = true;
                    }
                }
            }
            assertArrayEquals(squares, covered);
        }
    }

    /** What lies still costs next to nothing, however large it is. */
    @Test
    void aWholeSectionIsOnePiece() {
        boolean[] squares = new boolean[WIDE * WIDE];
        Arrays.fill(squares, true);
        assertEquals(List.of(new Rectangle(0, 0, WIDE, WIDE)), Squares.joined(squares, WIDE));
    }

    /** Shader packs move plants by up to two squares. What covers a plant has to be there wherever it goes, but not much farther. */
    @Test
    void whatIsEnlargedReachesAsFarAsItShould() {
        int by = 2;
        for (int size : new int[] {1, 2, 4}) {
            boolean[] squares = grass(size);
            int across = (WIDE + 2 * by) / size;
            boolean[] enlarged = Squares.enlarged(squares, WIDE, by, size);
            assertEquals(across * across, enlarged.length);
            for (int i = 0; i < (WIDE + 2 * by) * (WIDE + 2 * by); i++) {
                int column = i % (WIDE + 2 * by);
                int row = i / (WIDE + 2 * by);
                boolean covered = enlarged[row / size * across + column / size];
                assertTrue(covered || !isNear(squares, column - by, row - by, by), "Not covered with squares of " + size);
                assertTrue(!covered || isNear(squares, column - by, row - by, by + size - 1), "Covered too far away with squares of " + size);
            }
        }
    }

    private static boolean isNear(boolean[] squares, int column, int row, int by) {
        for (int i = 0; i < squares.length; i++) {
            if (squares[i] && Math.abs(i % WIDE - column) <= by && Math.abs(i / WIDE - row) <= by) {
                return true;
            }
        }
        return false;
    }

    /** Every edge belongs to the square on one side of it, and all of them together go around everything. */
    @Test
    void edgesAreWhereNothingIsBeside() {
        boolean[] squares = {
            true, true, false,
            true, false, false,
            false, false, true};
        assertArrayEquals(new boolean[] {true, false, false, true, false, false, false, false, true}, Squares.edge(squares, 3, -1, 0));
        assertArrayEquals(new boolean[] {false, true, false, true, false, false, false, false, true}, Squares.edge(squares, 3, 1, 0));
        assertArrayEquals(new boolean[] {true, true, false, false, false, false, false, false, true}, Squares.edge(squares, 3, 0, -1));
        assertArrayEquals(new boolean[] {false, true, false, true, false, false, false, false, true}, Squares.edge(squares, 3, 0, 1));
    }

    /** Hundreds of plants may be covered at once, and with a shader pack each is a box: with one box for each piece the game would slow down. */
    @Test
    void theBoxAroundAPlantHasFewSides() {
        for (int seed = 0; seed < 50; seed++) {
            boolean[] grass = grass(seed);
            int alone = 5 * Squares.joined(grass, WIDE).size();
            assertTrue(sides(grass, 2) <= Math.min(24, alone / 2), sides(grass, 2) + " sides instead of " + alone);
            assertTrue(sides(grass, 4) <= sides(grass, 2), "From farther away there are more");
        }
    }

    private static int sides(boolean[] squares, int size) {
        int wide = (WIDE + 4) / size;
        boolean[] box = Squares.enlarged(squares, WIDE, 2, size);
        return Squares.joined(box, wide).size() + Stream.of(new int[] {-1, 0}, new int[] {1, 0}, new int[] {0, -1}, new int[] {0, 1})
            .mapToInt(side -> Squares.joined(Squares.edge(box, wide, side[0], side[1]), wide).size()).sum();
    }

    /** Blades that lean over, up to different heights. */
    private static boolean[] grass(int seed) {
        Random random = new Random(seed);
        boolean[] grass = new boolean[WIDE * WIDE];
        for (int blade = 0; blade < 7; blade++) {
            int from = 1 + blade * 2;
            int high = 6 + random.nextInt(8);
            int leans = random.nextInt(5) - 2;
            for (int up = 0; up < high; up++) {
                int column = Math.max(0, Math.min(WIDE - 1, from + leans * up / high));
                grass[(WIDE - 1 - up) * WIDE + column] = true;
            }
        }
        return grass;
    }

    /** Through the pictures of these items the outside is seen: they need a hole, and nothing around it may leak. */
    @Test
    void iconsOfTheOutsideHaveHoles() throws IOException {
        for (String icon : List.of("outside_rift", "unwritten_book")) {
            Path file = ArchitectureCheck.findRoot(Path.of("")).resolve("src/main/resources/assets/dustandash/textures/item/" + icon + ".png");
            BufferedImage picture = ImageIO.read(file.toFile());
            boolean[] solid = new boolean[WIDE * WIDE];
            for (int i = 0; i < solid.length; i++) {
                solid[i] = picture.getRGB(i % WIDE, i / WIDE) >>> 24 != 0;
            }
            int holes = 0;
            for (boolean hole : Squares.enclosed(solid, WIDE)) {
                holes += hole ? 1 : 0;
            }
            assertTrue(holes >= 40, icon + " has only " + holes + " pixels through which the outside is seen");
        }
    }
}
