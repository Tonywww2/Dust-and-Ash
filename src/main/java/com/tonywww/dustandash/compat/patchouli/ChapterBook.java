package com.tonywww.dustandash.compat.patchouli;

import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.content.boss.client.ChapterClient;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.Canvas.Hole;
import com.tonywww.dustandash.platform.compat.patchouli.PlatformBooks;

import java.util.List;

/**
 * The guide book after pure darkness has eaten through it: the book of the mod, with two black pages behind the end of each of the
 * {@link #HOSTS}. {@code gradle/unwritten-book.gradle.kts} makes its files from those of the other one.
 */
public final class ChapterBook {
    public static final String NAME = "unwritten_book";
    /** The entries with a leaf of the {@link Chapter}, in their order. */
    public static final List<String> HOSTS = List.of("dust/dust_source", "ash/ash_collector", "equipment/crystal", "material/gem", "fission_reactor/neutron",
        "beginning/ch0");

    /** Of the pages in the open book. */
    private static final int LEFT_PAGE = 8;
    private static final int RIGHT_PAGE = 137;
    private static final int PAGE_Y = 7;

    private ChapterBook() {
    }

    public static void bootstrap() {
        ChapterClient.openWith(() -> PlatformBooks.open(NAME));
        PlatformBooks.onDraw(NAME, ChapterBook::draw);
    }

    private static void draw(Canvas canvas, List<PlatformBooks.View> views) {
        for (PlatformBooks.View view : views) {
            if (view instanceof PlatformBooks.Link link) {
                link(canvas, link);
            } else if (view instanceof PlatformBooks.Entry entry && isWaiting(HOSTS.indexOf(entry.path()))) {
                corners(canvas, entry);
            }
        }
    }

    /** Whether there are black pages that the player has not read. */
    private static boolean isWaiting(int leaf) {
        return leaf >= 0 && !ChapterClient.isRead(leaf + 1);
    }

    /** What is dissolving shows a hole in its icon. */
    private static void link(Canvas canvas, PlatformBooks.Link link) {
        for (int leaf = 0; leaf < HOSTS.size(); leaf++) {
            String host = HOSTS.get(leaf);
            if (isWaiting(leaf) && (link.isCategory() ? host.startsWith(link.path() + "/") : host.equals(link.path()))) {
                canvas.hole(Hole.SPOT, link.x() + (link.isCategory() ? 17 : 3), link.y() + (link.isCategory() ? 16 : 4), link.isCategory() ? 6 : 4, leaf);
            }
        }
    }

    /** The nearer the black pages are, the larger are the holes in the outer corners of the paper. */
    private static void corners(Canvas canvas, PlatformBooks.Entry entry) {
        for (int side = 0; side < 2; side++) {
            int page = entry.number() + side;
            if (page < entry.paper()) {
                Hole hole = side == 0 ? Hole.LEFT_CORNER : Hole.RIGHT_CORNER;
                canvas.hole(hole, entry.x() + (side == 0 ? LEFT_PAGE : RIGHT_PAGE + Hole.PAGE.width - hole.width), entry.y() + PAGE_Y + Hole.PAGE.height - hole.height,
                    0.3 + 0.7 * (page + 1) / entry.paper(), page % 32);
            }
        }
    }
}
