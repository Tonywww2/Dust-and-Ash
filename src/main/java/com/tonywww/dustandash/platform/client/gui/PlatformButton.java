package com.tonywww.dustandash.platform.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** A button that draws itself. Its message is only read aloud. */
public abstract class PlatformButton extends Button {
    protected PlatformButton(int x, int y, int width, int height, Component message, Runnable onPress) {
        super(x, y, width, height, message, button -> onPress.run(), DEFAULT_NARRATION);
    }

    /** Draws the button in window coordinates. */
    protected abstract void draw(Canvas canvas);

    /** Whether the mouse or the keyboard points at the button. */
    protected boolean isPointedAt() {
        //? if >=26.4 {
        /*return isHighlighted();
        *///?} else {
        return isHoveredOrFocused();
        //?}
    }

    //? if <26.1 {
    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        draw(new Canvas(graphics, Minecraft.getInstance().font));
    }
    //?}

    //? if >=26.1 && <26.4 {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(new Canvas(graphics, Minecraft.getInstance().font));
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor graphics) {
        draw(new Canvas(graphics, Minecraft.getInstance().font));
    }
    *///?}
}
