package com.tonywww.dustandash.content.machine.milling.client;

import com.tonywww.dustandash.content.machine.milling.MillingMachineContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class MillingMachineScreen extends PlatformScreen<MillingMachineContainerMenu> {
    private static final String TEXTURE = "textures/gui/milling_machine_gui.png";
    private static final int TEXTURE_WIDTH = 256;
    private static final int TEXTURE_HEIGHT = 320;

    public MillingMachineScreen(MillingMachineContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, 175, 173, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        if (!menu.isWorkSpaceEmpty()) {
            canvas.blit(TEXTURE, leftPos + 69, topPos + 1, 0, 173, 100, 86, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
    }
}
