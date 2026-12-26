package com.tonywww.dustandash;

import com.tonywww.dustandash.content.boss.rules.BossDecay;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The outside eats its way through the body of the boss from the beginning, and always further. */
class BossDecayTest {
    private static final int BLOCKS = 200;

    @Test
    void moreAndMoreOfTheBodyIsOpen() {
        double before = 0;
        for (int percent = 0; percent <= 100; percent += 5) {
            double open = open(percent / 100.0);
            assertTrue(open > before, "At " + percent + " % lost " + open + " is open, before that it was " + before);
            before = open;
        }
        assertEquals(0.05, open(0), 0.03, "Open at the beginning");
        assertEquals(0.6, open(1), 0.08, "Open in the end");
    }

    @Test
    void whatIsGoneStaysGone() {
        for (int block = 0; block < BLOCKS; block++) {
            assertTrue(!BossDecay.isGone(block, 0), "Block " + block + " is gone before anything happened");
            for (int percent = 5; percent <= 100; percent += 5) {
                assertTrue(!BossDecay.isGone(block, percent / 100.0 - 0.05) || BossDecay.isGone(block, percent / 100.0), "Block " + block + " comes back");
            }
        }
    }

    /** Around the edge of a block, too, only the outside is seen. */
    @Test
    void whatCoversTwoSidesMeetsAtTheirEdge() {
        double half = 0.4;
        double before = 0.012;
        assertEquals(-half - before, half * BossDecay.edge(0, before / half), 1e-9);
        assertEquals(half + before, half * BossDecay.edge(BossDecay.PARTS, before / half), 1e-9);
        assertEquals(0, BossDecay.edge(BossDecay.PARTS / 2, before / half), 1e-9);
    }

    /** The part of the surface of all blocks that is open, on the average of some time. */
    private static double open(double lost) {
        int open = 0;
        int all = 0;
        int last = BossDecay.PARTS - 1;
        for (int block = 0; block < BLOCKS; block++) {
            for (int time = 0; time < 400; time += 40) {
                double part = BossDecay.open(block, lost, time);
                for (int x = 0; x <= last; x++) {
                    for (int y = 0; y <= last; y++) {
                        for (int z = 0; z <= last; z++) {
                            if (x % last == 0 || y % last == 0 || z % last == 0) {
                                all++;
                                open += part > BossDecay.rank(block, x, y, z) ? 1 : 0;
                            }
                        }
                    }
                }
            }
        }
        return (double) open / all;
    }
}
