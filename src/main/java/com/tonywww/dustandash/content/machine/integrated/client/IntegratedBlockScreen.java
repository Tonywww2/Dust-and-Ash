package com.tonywww.dustandash.content.machine.integrated.client;

import com.tonywww.dustandash.content.machine.integrated.IntegratedBlockContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class IntegratedBlockScreen extends PlatformScreen<IntegratedBlockContainerMenu> {
    private static final String TEXTURE = "textures/gui/integrated_block_gui.png";

    public IntegratedBlockScreen(IntegratedBlockContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight + 2);
        if (menu.isBeaconOn()) {
            canvas.blit(TEXTURE, leftPos + 57, topPos + 3, 176, 46, 62, 162);
        }
        // One more part of the frame lights up with each level.
        int level = menu.getStructureLevel();
        if (level > 0) {
            canvas.blit(TEXTURE, leftPos + 54, topPos + 27, 176, 0, 9, 9);
            canvas.blit(TEXTURE, leftPos + 113, topPos + 27, 179, 0, 9, 9);
            canvas.blit(TEXTURE, leftPos + 54, topPos + 64, 176, 3, 9, 9);
            canvas.blit(TEXTURE, leftPos + 113, topPos + 64, 179, 3, 9, 9);
        }
        if (level > 1) {
            canvas.blit(TEXTURE, leftPos + 61, topPos + 27, 188, 0, 54, 46);
        }
        if (level > 2) {
            canvas.blit(TEXTURE, leftPos + 32, topPos + 33, 0, 168, 112, 34);
        }
    }
}
