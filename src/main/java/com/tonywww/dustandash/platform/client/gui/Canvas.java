package com.tonywww.dustandash.platform.client.gui;

import com.mojang.blaze3d.platform.Window;
import com.tonywww.dustandash.platform.PlatformIdentifier;
import com.tonywww.dustandash.platform.client.Outside;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FontDescription;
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
    private static final Style SMALL = small();

    private final Font font;

    /** Holes through which the place beyond the world is seen, see {@code shaders/include/outside_hole.glsl}. Their order counts there. */
    public enum Hole {
        /** In a black page of a guide book, 127 × 165. */
        PAGE(127, 165),
        /** In the lower corners of such a page. */
        LEFT_CORNER(40, 40),
        RIGHT_CORNER(40, 40),
        /** A round one in paper. */
        SPOT(0, 0),
        /** A round one in nothing, without a torn edge. */
        AIR(0, 0);

        public final int width;
        public final int height;

        Hole(int width, int height) {
            this.width = width;
            this.height = height;
        }
    }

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

    /** A page or corner with its upper left corner at (x, y), open from 0 to 1. The seed, from 0 to 31, decides how it is torn. */
    public void hole(Hole hole, int x, int y, double open, int seed) {
        Outside.hole(graphics, x, y, 0, 0, hole.width, hole.height, code(hole, seed, open * 255));
    }

    /** A round one around (x, y). */
    public void hole(Hole hole, int x, int y, int radius, int seed) {
        int side = radius + radius / 6 + 3;
        Outside.hole(graphics, x - side, y - side, side, side, 2 * side, 2 * side, code(hole, seed, radius * 2));
    }

    /** What the shader has to know, in the four bytes of a colour. The eye follows the mouse a little. */
    private static int code(Hole hole, int seed, double open) {
        Minecraft minecraft = Minecraft.getInstance();
        MouseHandler mouse = minecraft.mouseHandler;
        Window window = minecraft.getWindow();
        //? if >=26.4 {
        /*double x = mouse.getScaledXPos(window) / window.getGuiScaledWidth();
        double y = 1 - mouse.getScaledYPos(window) / window.getGuiScaledHeight();
        *///?} else {
        double x = mouse.xpos() / window.getScreenWidth();
        double y = 1 - mouse.ypos() / window.getScreenHeight();
        //?}
        return part(y * 254 + 1) << 24 | hole.ordinal() * 32 + seed << 16 | part(open) << 8 | part(x * 255);
    }

    private static int part(double value) {
        return (int) Math.max(0, Math.min(255, value));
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

    /** Text in the narrow letters of guide books. */
    public static Component small(String text) {
        return Component.literal(text).withStyle(SMALL);
    }

    private static Style small() {
        //? if >=26.1 {
        /*return Style.EMPTY.withFont(new FontDescription.Resource(PlatformIdentifier.id("minecraft", "uniform")));
        *///?} else {
        return Style.EMPTY.withFont(PlatformIdentifier.id("minecraft", "uniform"));
        //?}
    }

    /** An item without its count and durability. */
    public void item(ItemStack stack, int x, int y) {
        //? if >=26.1 {
        /*graphics.item(stack, x, y);
        *///?} else {
        graphics.renderItem(stack, x, y);
        //?}
    }

    /**
     * The same at a place between two pixels. Of items that overlap, the one with the greater {@code depth} is in front; it has
     * to be drawn last, too, because newer versions only go by the order.
     */
    public void item(ItemStack stack, float x, float y, float depth) {
        //? if >=26.1 {
        /*graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.item(stack, 0, 0);
        graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, depth);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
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
