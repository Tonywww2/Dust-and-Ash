package com.tonywww.dustandash.content.boss.client;

import com.tonywww.dustandash.content.boss.Chapter;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformPlainScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The {@link Chapter} as a book of its own, for a game without guide books. */
final class ChapterScreen extends PlatformPlainScreen {
    private static final int WIDTH = 272;
    private static final int HEIGHT = 180;
    private static final int LEFT_PAGE = 8;
    private static final int RIGHT_PAGE = 137;
    private static final int PAGE_Y = 7;
    private static final int ARROW = 0xFFD8D4C8;
    /** Edges of the cover and of the paper from the outside in: x, y and colour. */
    private static final int[][] BOOK = {{0, 1, 0xFF181818}, {2, 1, 0xFF3C3C3C}, {4, 3, 0xFF2E2E2E}, {7, 6, 0xFFB9A283}, {8, 7, 0xFFFCF6E4}, {16, 14, 0xFFFFFAEE}};

    /** Two for each time the book is opened. */
    private static final List<String> PAGES = Stream.of(
        Stream.of(ChapterPages.INTRO, ChapterPages.INDEX),
        IntStream.rangeClosed(1, Chapter.LEAVES).boxed().flatMap(leaf -> Stream.of(ChapterPages.VERSE + leaf, ChapterPages.DOING + leaf)),
        Stream.of(ChapterPages.SIGN, ChapterPages.VERSE + Chapter.SIGN, ChapterPages.DOING + Chapter.SIGN, ChapterPages.SIGNS, ChapterPages.WON,
            ChapterPages.END)).flatMap(pages -> pages).toList();

    /** Where they stopped reading. */
    private static int spread;

    private long opened = System.nanoTime();

    ChapterScreen() {
        super(Component.translatable(Chapter.BOOK.get().getDescriptionId()));
    }

    private int bookX() {
        return (width - WIDTH) / 2;
    }

    private int bookY() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void draw(Canvas canvas, int mouseX, int mouseY) {
        int x = bookX();
        int y = bookY();
        for (int[] edge : BOOK) {
            canvas.fill(x + edge[0], y + edge[1], x + WIDTH - edge[0], y + HEIGHT - edge[1], edge[2]);
        }
        canvas.fill(x + 133, y + 7, x + 139, y + HEIGHT - 7, 0xFFF3E8C8);
        ChapterPages.draw(canvas, PAGES.get(2 * spread), x + LEFT_PAGE, y + PAGE_Y, mouseX, mouseY, false, opened);
        ChapterPages.draw(canvas, PAGES.get(2 * spread + 1), x + RIGHT_PAGE, y + PAGE_Y, mouseX, mouseY, true, opened);
        if (spread > 0) {
            arrow(canvas, x + 14, y + HEIGHT + 4, -1);
        }
        if (2 * spread + 2 < PAGES.size()) {
            arrow(canvas, x + WIDTH - 14, y + HEIGHT + 4, 1);
        }
    }

    private static void arrow(Canvas canvas, int x, int y, int direction) {
        for (int column = 0; column < 5; column++) {
            int left = x - direction * column * 2;
            canvas.fill(left, y + 4 - column, left + 2, y + 5 + column, ARROW);
        }
    }

    @Override
    protected void click(int mouseX, int mouseY) {
        int x = mouseX - bookX();
        int y = mouseY - bookY();
        if (y >= HEIGHT && y < HEIGHT + 16 && x >= 0 && x < WIDTH && (x < 30 || x > WIDTH - 30)) {
            turn(x < 30 ? -1 : 1);
            return;
        }
        boolean right = x >= RIGHT_PAGE;
        int leaf = ChapterPages.click(PAGES.get(2 * spread + (right ? 1 : 0)), x - (right ? RIGHT_PAGE : LEFT_PAGE), y - PAGE_Y);
        if (leaf > 0) {
            turn(leaf - spread);
        }
    }

    @Override
    protected void turn(int direction) {
        int next = Math.max(0, Math.min(PAGES.size() / 2 - 1, spread + direction));
        if (next != spread) {
            spread = next;
            opened = System.nanoTime();
        }
    }
}
