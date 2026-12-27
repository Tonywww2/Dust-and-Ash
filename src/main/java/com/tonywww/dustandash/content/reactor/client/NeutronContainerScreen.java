package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.reactor.beam.NeutronContainerEntity;
import com.tonywww.dustandash.content.reactor.beam.NeutronContainerMenu;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import com.tonywww.dustandash.platform.client.gui.PlatformScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

import static com.tonywww.dustandash.content.reactor.client.Terminal.NEUTRON;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_BRIGHT;
import static com.tonywww.dustandash.content.reactor.client.Terminal.TEXT_DIM;
import static com.tonywww.dustandash.content.reactor.client.Terminal.compact;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawFitted;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawRightAligned;
import static com.tonywww.dustandash.content.reactor.client.Terminal.drawTitle;

/** How many neutrons there are, where they go, and what the decayed ones have left. */
public class NeutronContainerScreen extends PlatformScreen<NeutronContainerMenu> {
    private static final String TEXTURE = "textures/gui/neutron_container.png";
    private static final String KEY = "screen.dustandash.neutron_container";
    private static final int GUI_WIDTH = 197;
    private static final int GUI_HEIGHT = 160;

    public NeutronContainerScreen(NeutronContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY) {
        canvas.blit(TEXTURE, leftPos, topPos, 0, 0, GUI_WIDTH, GUI_HEIGHT);
        Terminal.drawBar(canvas, leftPos + 9, topPos + 29, 113, menu.getNeutrons() / (double) NeutronContainerEntity.CAPACITY, NEUTRON);
    }

    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        drawTitle(canvas, title);

        drawLine(canvas, "amount", Component.literal(compact(menu.getNeutrons()) + " / " + compact(NeutronContainerEntity.CAPACITY)), 8, 124, 19);
        double halfLife = menu.getGrade().halfLife();
        drawLine(canvas, "half_life", halfLife <= 0 ? Component.translatable(KEY + ".never")
            : Component.translatable(KEY + ".minutes", halfLife == Math.rint(halfLife) ? String.valueOf((long) halfLife) : String.valueOf(halfLife)), 8, 124, 40);
        drawFitted(canvas, Component.translatable(KEY + ".sides"), 8, 60, 115, TEXT_DIM);

        drawLine(canvas, "received", rate(menu.getReceived()), 133, 189, 18);
        drawLine(canvas, "sent", rate(menu.getSent()), 133, 189, 27);
        drawLine(canvas, "decayed", rate(menu.getDecayed()), 133, 189, 61);
    }

    private static Component rate(int neutrons) {
        return Component.literal(compact(neutrons));
    }

    private static void drawLine(Canvas canvas, String name, Component value, int left, int right, int y) {
        drawFitted(canvas, Component.translatable(KEY + "." + name), left, y, right - left - 3 - canvas.width(value), TEXT_DIM);
        drawRightAligned(canvas, value, right, y, value.getString().equals("0") ? TEXT : TEXT_BRIGHT);
    }

    @Override
    protected void drawOverlay(Canvas canvas, int mouseX, int mouseY) {
        if (isHovering(8, 18, 116, 16, mouseX, mouseY)) {
            drawHint(canvas, mouseX, mouseY, "amount", menu.getNeutrons(), NeutronContainerEntity.CAPACITY);
        } else if (isHovering(131, 60, 60, 11, mouseX, mouseY)) {
            drawHint(canvas, mouseX, mouseY, "decayed", NeutronContainerEntity.DECAYS_PER_ITEM);
        } else if (isHovering(131, 17, 60, 18, mouseX, mouseY)) {
            drawHint(canvas, mouseX, mouseY, "rates");
        }
    }

    private static void drawHint(Canvas canvas, int mouseX, int mouseY, String name, Object... values) {
        canvas.tooltip(List.of(Component.translatable(KEY + ".hint." + name, values)), mouseX, mouseY);
    }
}
