package com.tonywww.dustandash.platform.client;

import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.gui.Font;

/** A drawn part below the lines of a tooltip, see {@link PlatformClient#onTooltipPart}. */
public interface TooltipPart {
    int height();

    int width(Font font);

    /** Draws the part with its upper left corner at (x, y). */
    void draw(Canvas canvas, Font font, int x, int y);
}
