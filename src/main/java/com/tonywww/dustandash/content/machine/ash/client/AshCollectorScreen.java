package com.tonywww.dustandash.content.machine.ash.client;

import com.tonywww.dustandash.content.machine.ash.AshCollectorContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class AshCollectorScreen extends PlatformScreen<AshCollectorContainerMenu> {
    private static final String TEXTURE = "textures/gui/ash_collector_gui.png";

    public AshCollectorScreen(AshCollectorContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight + 2);
        if (menu.shouldWork()) {
            canvas.blit(TEXTURE, leftPos + 75, topPos + 5, 176, 0, 26, 21);
        }
    }
}
