package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.chamber.NeutronStore;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.world.item.ItemStack;

/** The golden mark in the corner of an item that is full of neutrons, and the bar of one that is made to hold them. */
final class NeutronMark {
    // The colours of NeutronTooltip.
    private static final int PANEL = 0xFF0F1712;
    private static final int NEUTRON = 0xFFD0C05C;

    private NeutronMark() {
    }

    static void draw(Canvas canvas, ItemStack stack, int x, int y) {
        if (stack.getItem() instanceof NeutronStore store) {
            int neutrons = store.neutrons(stack, NeutronTooltip.now());
            canvas.fill(x + 2, y + 13, x + 15, y + 15, PANEL);
            if (neutrons > 0) {
                canvas.fill(x + 2, y + 13, x + 2 + Math.max(1, (int) (13L * neutrons / store.neutronCapacity(stack))), y + 14, NEUTRON);
            }
        } else if (stack.is(ModTags.Items.NEUTRON_CONTAINER) && ItemNeutrons.isFull(stack)) {
            canvas.fill(x, y, x + 7, y + 7, PANEL);
            canvas.fill(x + 1, y + 1, x + 6, y + 6, NEUTRON);
            canvas.fill(x + 3, y + 2, x + 4, y + 5, PANEL);
            canvas.fill(x + 2, y + 3, x + 5, y + 4, PANEL);
        }
    }
}
