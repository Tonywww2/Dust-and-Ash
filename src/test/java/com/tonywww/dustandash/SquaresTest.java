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
