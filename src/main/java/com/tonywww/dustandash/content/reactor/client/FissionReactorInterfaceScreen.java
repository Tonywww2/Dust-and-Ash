package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.FissionReactorInterfaceContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class FissionReactorInterfaceScreen extends PlatformScreen<FissionReactorInterfaceContainerMenu> {
    private static final String TEXTURE = "textures/gui/fission_reactor_interface_gui.png";

    public FissionReactorInterfaceScreen(FissionReactorInterfaceContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight + 2);
    }
}
