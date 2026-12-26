package com.tonywww.dustandash.platform.client.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** Base of the mod's screens without a container. The game goes on behind them. */
public abstract class PlatformPlainScreen extends Screen {
    private static final int RIGHT = 262;
    private static final int LEFT = 263;

    protected PlatformPlainScreen(Component title) {
        super(title);
    }

    protected abstract void draw(Canvas canvas, int mouseX, int mouseY);

    /** The left button of the mouse. */
    protected abstract void click(int mouseX, int mouseY);

    /** The arrow keys or the wheel: -1 goes back and 1 goes on. */
    protected abstract void turn(int direction);

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    //? if >=26.1 {
    /*@Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            click((int) event.x(), (int) event.y());
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        turnBy(event.key());
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            click((int) mouseX, (int) mouseY);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        turnBy(key);
        return super.keyPressed(key, scanCode, modifiers);
    }
    //?}

    private void turnBy(int key) {
        if (key == RIGHT || key == LEFT) {
            turn(key == RIGHT ? 1 : -1);
        }
    }

    //? if forge {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        turn(amount < 0 ? 1 : -1);
        return true;
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double sideways, double amount) {
        turn(amount < 0 ? 1 : -1);
        return true;
    }
    *///?}

    //? if <26.1 {
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if forge {
        renderBackground(graphics);
        //?} else {
        /*renderTransparentBackground(graphics);
        *///?}
        draw(new Canvas(graphics, font), mouseX, mouseY);
    }
    //?}

    //? if >=26.1 && <26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        draw(new Canvas(graphics, font), mouseX, mouseY);
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        draw(new Canvas(graphics, font), graphics.mouseX(), graphics.mouseY());
    }
    *///?}
}
