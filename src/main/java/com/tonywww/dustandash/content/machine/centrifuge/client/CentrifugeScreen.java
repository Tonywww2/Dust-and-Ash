package com.tonywww.dustandash.content.machine.centrifuge.client;

import com.tonywww.dustandash.content.machine.centrifuge.CentrifugeContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CentrifugeScreen extends PlatformScreen<CentrifugeContainerMenu> {
    private static final String TEXTURE = "textures/gui/centrifuge_gui.png";
    private static final int PROGRESS_LENGTH = 39;

    public CentrifugeScreen(CentrifugeContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, 175, 172);
        // Two bars grow from the middle to both sides.
        int length = (int) (PROGRESS_LENGTH * menu.getProgressionRatio());
        canvas.blit(TEXTURE, leftPos + 99, topPos + 5, 61, 172, length, 3);
        canvas.blit(TEXTURE, leftPos + 77 - length, topPos + 5, PROGRESS_LENGTH - length, 172, length, 3);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
    }
}
