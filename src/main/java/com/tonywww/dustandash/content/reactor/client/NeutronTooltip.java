package com.tonywww.dustandash.content.reactor.client;

import com.tonywww.dustandash.content.material.ModTags;
import com.tonywww.dustandash.content.reactor.simulation.NeutronContainerUpdater;
import com.tonywww.dustandash.platform.client.TooltipPart;
import com.tonywww.dustandash.platform.client.gui.Canvas;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The amount of neutrons an item has absorbed, as text and as a bar at the end of its tooltip. */
final class NeutronTooltip implements TooltipPart {
    private static final int MAXIMUM = NeutronContainerUpdater.MAX_NEUTRON;
    private static final int MINIMUM_WIDTH = 96;
    private static final int TEXT_HEIGHT = 9;
    private static final int TEXT_TO_BAR_GAP = 2;
    private static final int BAR_HEIGHT = 7;
    private static final int BORDER_COLOR = 0xFF58727B;
    private static final int TRACK_COLOR = 0xFF10191D;
    private static final int FILL_TOP_COLOR = 0xFF7DEAFF;
    private static final int FILL_BOTTOM_COLOR = 0xFF247E9D;
    private static final int SEGMENT_COLOR = 0x8058727B;
    private static final int TEXT_COLOR = 0xFFE6F7FA;

    private final int neutron;
    private final Component label;

    private NeutronTooltip(int neutron) {
        this.neutron = neutron;
        this.label = Component.translatable("tooltip.dustandash.neutron_amount",
            Component.literal(Integer.toString(neutron)).withStyle(ChatFormatting.AQUA),
            Component.literal(Integer.toString(MAXIMUM)).withStyle(ChatFormatting.DARK_AQUA));
    }

    /** The bar of a stack that has been in a reactor, otherwise {@code null}. */
    @Nullable
    static TooltipPart of(ItemStack stack) {
        return isCharged(stack) ? new NeutronTooltip(NeutronContainerUpdater.getNeutron(stack)) : null;
    }

    /** Old versions wrote the amount into the item's description, which the bar replaces. */
    static void removeLegacyLore(ItemStack stack, List<Component> tooltip) {
        int count = isCharged(stack) ? NeutronContainerUpdater.getLegacyLoreCount(stack) : 0;
        for (int index = 1; index < tooltip.size() && count > 0; index++) {
            if (NeutronContainerUpdater.isLegacyLoreText(tooltip.get(index).getString())) {
                tooltip.remove(index--);
                count--;
            }
        }
    }

    private static boolean isCharged(ItemStack stack) {
        return stack.is(ModTags.Items.NEUTRON_CONTAINER) && NeutronContainerUpdater.hasNeutronData(stack);
    }

    @Override
    public int height() {
        return TEXT_HEIGHT + TEXT_TO_BAR_GAP + BAR_HEIGHT;
    }

    @Override
    public int width(Font font) {
        return Math.max(MINIMUM_WIDTH, font.width(label));
    }

    @Override
    public void draw(Canvas canvas, Font font, int x, int y) {
        canvas.text(label, x, y, TEXT_COLOR);
        int width = width(font);
        int top = y + TEXT_HEIGHT + TEXT_TO_BAR_GAP;
        int bottom = top + BAR_HEIGHT;
        canvas.fill(x, top, x + width, bottom, BORDER_COLOR);
        canvas.fill(x + 1, top + 1, x + width - 1, bottom - 1, TRACK_COLOR);
        int innerWidth = width - 2;
        int fillWidth = Math.round(innerWidth * ((float) neutron / MAXIMUM));
        if (fillWidth > 0) {
            canvas.fillGradient(x + 1, top + 1, x + 1 + fillWidth, bottom - 1, FILL_TOP_COLOR, FILL_BOTTOM_COLOR);
        }
        for (int segment = 1; segment < 4; segment++) {
            int left = x + 1 + Math.round(innerWidth * segment / 4F);
            canvas.fill(left, top + 1, left + 1, bottom - 1, SEGMENT_COLOR);
        }
    }
}
