package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.chamber.NeutronStore;
import com.tonywww.dustandash.content.reactor.item.ItemNeutrons;
import com.tonywww.dustandash.platform.client.TooltipPart;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** The amount of neutrons an item has absorbed, at the end of its tooltip: a small copy of the reactor controller's terminal. */
final class NeutronTooltip implements TooltipPart {
    private static final int MINIMUM_WIDTH = 122;
    private static final int PANEL_HEIGHT = 27;
    private static final int GAP_BELOW = 1;
    private static final int TEXT_LEFT = 7;
    private static final int TEXT_TOP = 5;
    private static final int TEXT_GAP = 8;
    private static final int BAR_INSET = 5;
    private static final int BAR_TOP = 17;
    private static final int BAR_HEIGHT = 4;
    private static final int BAR_SECTIONS = 5;

    // The colours of FissionReactorControllerScreen and its texture.
    private static final int FRAME = 0xFF46745A;
    private static final int PANEL = 0xFF0F1712;
    private static final int SCAN_LINE = 0xFF121C16;
    private static final int CORNER = 0xFF7FB08E;
    private static final int BAR_FRAME = 0xFF2B4635;
    private static final int TRACK = 0xFF0B100D;
    private static final int NEUTRON = 0xFFD0C05C;
    private static final int TEXT_BRIGHT = 0xFFD9F5CD;
    private static final int TEXT_DIM = 0xFF71977A;

    private final int neutron;
    private final int maximum;
    private final Component label;
    private final Component amount;

    private NeutronTooltip(int neutron, int maximum) {
        this.neutron = neutron;
        this.maximum = maximum;
        this.label = Component.literal("> ").append(Component.translatable(
            isFull() ? "tooltip.dustandash.neutron_full" : "tooltip.dustandash.neutron_amount"));
        this.amount = Component.literal(String.format(Locale.ROOT, "%,d / %,d", neutron, maximum));
    }

    /** The panel of a stack that has absorbed neutrons or is made to hold them, otherwise {@code null}. */
    @Nullable
    static TooltipPart of(ItemStack stack) {
        if (stack.getItem() instanceof NeutronStore store) {
            return new NeutronTooltip(store.neutrons(stack, now()), store.neutronCapacity(stack));
        }
        return isCharged(stack) ? new NeutronTooltip(ItemNeutrons.get(stack), ItemNeutrons.MOST) : null;
    }

    /** Old versions wrote the amount into the item's description, which the panel replaces. */
    static void removeLegacyLore(ItemStack stack, List<Component> tooltip) {
        int count = isCharged(stack) ? ItemNeutrons.getLegacyLoreCount(stack) : 0;
        for (int index = 1; index < tooltip.size() && count > 0; index++) {
            if (ItemNeutrons.isLegacyLoreText(tooltip.get(index).getString())) {
                tooltip.remove(index--);
                count--;
            }
        }
    }

    /** The time of the world the player is in. Neutrons decay. */
    static long now() {
        Level level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getGameTime();
    }

    private static boolean isCharged(ItemStack stack) {
        return stack.is(ModTags.Items.NEUTRON_CONTAINER) && ItemNeutrons.isPresent(stack);
    }

    private boolean isFull() {
        return neutron >= maximum;
    }

    @Override
    public int height() {
        return PANEL_HEIGHT + GAP_BELOW;
    }

    @Override
    public int width(Font font) {
        return Math.max(MINIMUM_WIDTH, TEXT_LEFT + font.width(label) + TEXT_GAP + font.width(amount) + BAR_INSET);
    }

    @Override
    public void draw(Canvas canvas, Font font, int x, int y) {
        int right = x + width(font);
        drawPanel(canvas, x, y, right, y + PANEL_HEIGHT);
        canvas.text(label, x + TEXT_LEFT, y + TEXT_TOP, isFull() ? NEUTRON : TEXT_DIM);
        // The width of a text includes the gap after its last letter.
        canvas.text(amount, right - BAR_INSET + 1 - font.width(amount), y + TEXT_TOP, TEXT_BRIGHT);
        drawBar(canvas, x + BAR_INSET, y + BAR_TOP, right - BAR_INSET);
    }

    private static void drawPanel(Canvas canvas, int left, int top, int right, int bottom) {
        canvas.fill(left, top, right, bottom, FRAME);
        canvas.fill(left + 1, top + 1, right - 1, bottom - 1, PANEL);
        for (int line = top + 2; line < bottom - 1; line += 2) {
            canvas.fill(left + 1, line, right - 1, line + 1, SCAN_LINE);
        }
        canvas.fill(left + 3, top + 3, left + 6, top + 4, CORNER);
        canvas.fill(left + 3, top + 3, left + 4, top + 6, CORNER);
    }

    private void drawBar(Canvas canvas, int left, int top, int right) {
        int width = right - left;
        int bottom = top + BAR_HEIGHT;
        canvas.fill(left - 1, top - 1, right + 1, bottom + 1, BAR_FRAME);
        canvas.fill(left, top, right, bottom, TRACK);
        if (neutron > 0) {
            // The first neutron can be seen, and only the last one fills the bar.
            canvas.fill(left, top, left + Math.max(1, (int) ((long) width * neutron / maximum)), bottom, NEUTRON);
        }
        for (int section = 1; section < BAR_SECTIONS; section++) {
            int mark = left + Math.round(width * section / (float) BAR_SECTIONS);
            canvas.fill(mark, bottom + 1, mark + 1, bottom + 3, FRAME);
        }
    }
}
