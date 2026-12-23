package com.tonywww.dustandash.content.machine.ionizer.client;

import com.tonywww.dustandash.content.machine.ionizer.IonizerContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class IonizerScreen extends PlatformScreen<IonizerContainerMenu> {
    private static final String TEXTURE = "textures/gui/ionizer_gui.png";

    public IonizerScreen(IonizerContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, 175, 172);
        canvas.blit(TEXTURE, leftPos + 74, topPos + 28, 88, 172, (int) (30 * menu.getProgressionRatio()), 9);
        if (menu.hasFirstElectrode()) {
            canvas.blit(TEXTURE, leftPos + 61, topPos + 40, 84, 172, 2, 16);
        }
        if (menu.hasSecondElectrode()) {
            canvas.blit(TEXTURE, leftPos + 113, topPos + 40, 86, 172, 2, 16);
        }
        if (menu.getBelowAvailable()) {
            canvas.blit(TEXTURE, leftPos + 46, topPos + 48, 0, 172, 83, 40);
        }
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
    }
}
