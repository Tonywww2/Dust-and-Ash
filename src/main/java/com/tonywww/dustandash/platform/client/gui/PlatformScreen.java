package com.tonywww.dustandash.platform.client.gui;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/**
 * Base of the mod's container screens. The background is drawn in window coordinates, the labels relative to the corner of
 * the picture ({@code leftPos}, {@code topPos}), and the overlay last, for tooltips of the screen's own parts.
 */
public abstract class PlatformScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {
    /** Colour of the vanilla labels. */
    protected static final int LABEL_COLOR = 0x404040;
    private static final int DEFAULT_WIDTH = 176;
    private static final int DEFAULT_HEIGHT = 166;

    private final List<PlatformEditBox> editBoxes = new ArrayList<>();

    /** A screen of the usual size, 176 × 166. */
    protected PlatformScreen(M menu, Inventory inventory, Component title) {
        this(menu, inventory, title, DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    protected PlatformScreen(M menu, Inventory inventory, Component title, int width, int height) {
        //? if >=26.1 {
        /*super(menu, inventory, title, width, height);
        *///?} else {
        super(menu, inventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        //?}
    }

    /** Draws the picture behind the slots. */
    protected abstract void drawBackground(Canvas canvas, int mouseX, int mouseY);

    /** Draws the title and the name of the player's inventory. */
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        canvas.text(this.title, this.titleLabelX, this.titleLabelY, LABEL_COLOR);
        canvas.text(this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR);
    }

    /** Draws above slots and item tooltips. */
    protected void drawOverlay(Canvas canvas, int mouseX, int mouseY) {
    }

    /** Adds a text field that is drawn above everything else. Call in {@link #init}. */
    protected final void addEditBox(PlatformEditBox editBox) {
        addWidget(editBox);
        editBoxes.add(editBox);
    }

    @Override
    protected void init() {
        super.init();
        editBoxes.clear();
    }

    //? if forge {
    @Override
    protected void containerTick() {
        super.containerTick();
        editBoxes.forEach(PlatformEditBox::tick);
    }
    //?}

    //? if <26.1 {
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Other mods may leave a tint behind.
        graphics.setColor(1F, 1F, 1F, 1F);
        drawBackground(new Canvas(graphics, font), mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawLabels(new Canvas(graphics, font), mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        //? if forge {
        renderBackground(graphics);
        //?}
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        drawOverlay(new Canvas(graphics, font), mouseX, mouseY);
        editBoxes.forEach(editBox -> editBox.render(graphics, mouseX, mouseY, partialTick));
    }
    //?}

    //? if >=26.1 && <26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        drawBackground(new Canvas(graphics, font), mouseX, mouseY);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawLabels(new Canvas(graphics, font), mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        drawOverlay(new Canvas(graphics, font), mouseX, mouseY);
        editBoxes.forEach(editBox -> editBox.extractRenderState(graphics, mouseX, mouseY, partialTick));
    }
    *///?}

    //? if >=26.4 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        drawBackground(new Canvas(graphics, font), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        drawLabels(new Canvas(graphics, font), graphics.mouseX(), graphics.mouseY());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        drawOverlay(new Canvas(graphics, font), graphics.mouseX(), graphics.mouseY());
        editBoxes.forEach(editBox -> editBox.extractRenderState(graphics));
    }
    *///?}
}
