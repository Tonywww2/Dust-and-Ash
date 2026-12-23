package com.tonywww.dustandash.platform.client.gui;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
//? if >=26.1 && <26.4 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}

/**
 * Drawing for screens, overlays and tooltips with the same methods on every node. Textures are paths inside
 * {@code assets/dustandash}, such as {@code textures/gui/ionizer_gui.png}. Colours are ARGB; text without an alpha value
 * is opaque.
 */
public final class Canvas {
    /** Side of a texture whose size is not given. */
    private static final int TEXTURE_SIZE = 256;

    private final Font font;

    //? if >=26.1 {
    /*private final GuiGraphicsExtractor graphics;

    public Canvas(GuiGraphicsExtractor graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }
    *///?} else {
    private final GuiGraphics graphics;

    public Canvas(GuiGraphics graphics, Font font) {
        this.graphics = graphics;
        this.font = font;
    }
    //?}

    /** The part of a 256 × 256 texture that starts at (u, v), at its own size. */
    public void blit(String texture, int x, int y, int u, int v, int width, int height) {
        blit(texture, x, y, u, v, width, height, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** The part of a texture that starts at (u, v), at its own size. */
    public void blit(String texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        //? if <26.1 {
        // Without it the translucent parts are drawn opaque on 1.21.1, where a screen's background leaves blending off.
        RenderSystem.enableBlend();
        graphics.blit(PlatformIdentifier.id(texture), x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
        //?}
        //? if >=26.1 && <26.4 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, PlatformIdentifier.id(texture), x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
        *///?}
        //? if >=26.4 {
        /*graphics.blit(GuiPipeline.TEXTURED, PlatformIdentifier.id(texture), x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
        *///?}
    }

    public void fill(int left, int top, int right, int bottom, int argb) {
        graphics.fill(left, top, right, bottom, argb);
    }

    /** A vertical gradient. */
    public void fillGradient(int left, int top, int right, int bottom, int topArgb, int bottomArgb) {
        graphics.fillGradient(left, top, right, bottom, topArgb, bottomArgb);
    }

    /** Text without a shadow. */
    public void text(Component text, int x, int y, int color) {
        //? if >=26.1 {
        /*graphics.text(font, text, x, y, opaque(color), false);
        *///?} else {
        graphics.drawString(font, text, x, y, color, false);
        //?}
    }

    /** Text with a shadow. */
    public void shadowedText(Component text, int x, int y, int color) {
        //? if >=26.1 {
        /*graphics.text(font, text, x, y, opaque(color), true);
        *///?} else {
        graphics.drawString(font, text, x, y, color, true);
        //?}
    }

    /** Text without a shadow, broken into lines of at most {@code width} pixels. */
    public void wrappedText(Component text, int x, int y, int width, int color) {
        //? if >=26.1 {
        /*graphics.textWithWordWrap(font, text, x, y, width, opaque(color), false);
        *///?} else {
        graphics.drawWordWrap(font, text, x, y, width, color);
        //?}
    }

    public int width(Component text) {
        return font.width(text);
    }

    /** An item without its count and durability. */
    public void item(ItemStack stack, int x, int y) {
        //? if >=26.1 {
        /*graphics.item(stack, x, y);
        *///?} else {
        graphics.renderItem(stack, x, y);
        //?}
    }

    /** A tooltip at the mouse. */
    public void tooltip(List<Component> lines, int mouseX, int mouseY) {
        //? if >=26.1 {
        /*graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        *///?} else {
        graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        //?}
    }

    /** Runs {@code drawing} with (0, 0) at (x, y) and everything scaled by {@code scale}. */
    public void scaled(int x, int y, float scale, Runnable drawing) {
        //? if >=26.1 {
        /*graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        drawing.run();
        graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1F);
        drawing.run();
        graphics.pose().popPose();
        //?}
    }

    //? if >=26.1 {
    /*/^* Text colours need an alpha value since 1.21.6; before that a missing one meant opaque. ^/
    private static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }
    *///?}
}
