package com.tonywww.dustandash.compat.patchouli;

import com.tonywww.dustandash.content.boss.client.ChapterPages;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.compat.patchouli.PlatformBookPage;
import org.jetbrains.annotations.Nullable;

/** One of the {@link ChapterPages} in the guide book. The book's template {@code leaf} names this class. */
public final class ChapterPage extends PlatformBookPage {
    /** Black pages are larger than the part of a page that Patchouli writes on. */
    private static final int LEFT_X = -7;
    private static final int RIGHT_X = -4;
    private static final int Y = -11;

    private static int x(boolean right) {
        return right ? RIGHT_X : LEFT_X;
    }

    @Override
    protected void draw(Canvas canvas, String page, int mouseX, int mouseY, boolean right, long opened) {
        ChapterPages.draw(canvas, page, x(right), Y, mouseX, mouseY, right, opened);
    }

    @Nullable
    @Override
    protected String click(String page, int mouseX, int mouseY, boolean right) {
        int leaf = ChapterPages.click(page, mouseX - x(right), mouseY - Y);
        return leaf > 0 ? ChapterBook.HOSTS.get(leaf - 1) : null;
    }
}
